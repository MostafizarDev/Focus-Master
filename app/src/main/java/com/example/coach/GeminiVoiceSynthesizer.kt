package com.example.coach

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.util.Log
import com.example.data.local.UserSettings
import com.example.model.CoachLanguage
import com.example.model.CoachPersonaMode
import com.example.model.VoiceGenderPreference
import com.example.model.VoiceProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Synthesizes expressive, realistic teacher/assistant speech via Firebase AI Logic
 * (`gemini-3.1-flash-tts-preview`, no billing required) and streams the returned PCM/WAV
 * audio directly through [AudioTrack] with sentence-bounded chunking, transient Audio Focus
 * ducking, and a bounded LRU disk cache for repeated briefings and offline replay.
 */
class GeminiVoiceSynthesizer {

    private val activeTrackRef = AtomicReference<AudioTrack?>(null)
    private val stoppedFlag = AtomicBoolean(false)
    private var activeFocusRequest: AudioFocusRequest? = null
    private var activeAudioManager: AudioManager? = null

    @Volatile
    private var cooldownUntilMillis: Long = 0L

    fun isTemporarilyUnavailable(): Boolean = System.currentTimeMillis() < cooldownUntilMillis

    @OptIn(PublicPreviewAPI::class)
    suspend fun synthesizeAndPlay(
        rawText: String,
        settings: UserSettings,
        personaMode: CoachPersonaMode = settings.coachPersonaMode,
        context: Context? = null,
        allowCacheOffline: Boolean = false
    ): Boolean {
        if (!settings.aiNaturalVoiceEnabled) return false
        if (settings.offlineCoachOnly && !allowCacheOffline) return false

        val cleanText = HeadmasterTtsManager.sanitizeForNaturalSpeech(
            raw = rawText,
            preferBengali = settings.ttsLanguage != CoachLanguage.ENGLISH
        )
        if (cleanText.isBlank()) return false

        val chunks = splitIntoChunks(cleanText, MAX_CHUNK_CHARS, MAX_CHUNKS)
        if (chunks.isEmpty()) return false

        stop()
        stoppedFlag.set(false)

        val effectiveProfile = resolveEffectiveProfile(settings.voiceProfile, personaMode)
        val voiceName = selectVoiceName(settings.ttsGenderPreference, effectiveProfile)
        val appContext = context?.applicationContext
        val audioManager = appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null) {
            requestDuckingFocus(audioManager)
        }

        var playedAny = false
        try {
            for (chunk in chunks) {
                currentCoroutineContext().ensureActive()
                if (stoppedFlag.get()) return playedAny

                val cacheKey = buildCacheKey(
                    text = chunk,
                    voiceName = voiceName,
                    language = settings.ttsLanguage,
                    profile = effectiveProfile
                )
                var cached = appContext?.let { readCachedAudio(it, cacheKey) }

                if (cached == null) {
                    if (settings.offlineCoachOnly || isTemporarilyUnavailable()) {
                        return playedAny
                    }
                    val fetched = fetchAudioFromGemini(chunk, settings.ttsLanguage, effectiveProfile, voiceName)
                        ?: return playedAny
                    cached = fetched
                    if (appContext != null) {
                        writeCachedAudio(appContext, cacheKey, fetched.bytes, fetched.mimeType)
                    }
                }

                currentCoroutineContext().ensureActive()
                if (stoppedFlag.get()) return true

                val played = playAudioBytes(
                    bytes = cached.bytes,
                    mimeType = cached.mimeType,
                    volume = settings.ttsVolume
                )
                if (!played) return playedAny
                playedAny = true
            }
            return playedAny
        } catch (ce: CancellationException) {
            stop()
            throw ce
        } catch (e: Exception) {
            val msg = e.message.orEmpty().lowercase()
            if (e is QuotaExceededException ||
                (e is ServerException && ("403" in msg || "404" in msg || "429" in msg || "400" in msg))
            ) {
                cooldownUntilMillis = System.currentTimeMillis() + ERROR_COOLDOWN_MS
            }
            Log.w(TAG, "Gemini natural TTS fallback to device voice: ${e.javaClass.simpleName}: ${e.message}")
            return playedAny
        } finally {
            abandonDuckingFocus()
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun fetchAudioFromGemini(
        chunkText: String,
        language: CoachLanguage,
        profile: VoiceProfile,
        voiceName: String
    ): CachedAudio? {
        val prompt = buildExpressivePrompt(chunkText, language, profile)
        val audioPart = withTimeout(SYNTHESIS_TIMEOUT_MS) {
            val model = Firebase.ai.generativeModel(
                modelName = TTS_MODEL_ID,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(voice = Voice(voiceName))
                }
            )
            val response = model.generateContent(prompt)
            response.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { part ->
                    part.mimeType.startsWith("audio/", ignoreCase = true) &&
                        part.inlineData.isNotEmpty()
                }
        } ?: return null
        return CachedAudio(bytes = audioPart.inlineData, mimeType = audioPart.mimeType)
    }

    fun stop() {
        stoppedFlag.set(true)
        activeTrackRef.getAndSet(null)?.let { track ->
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
        abandonDuckingFocus()
    }

    private fun requestDuckingFocus(audioManager: AudioManager) {
        activeAudioManager = audioManager
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { }
                    .build()
                activeFocusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonDuckingFocus() {
        val am = activeAudioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activeFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                activeFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
        activeAudioManager = null
    }

    private suspend fun playAudioBytes(
        bytes: ByteArray,
        mimeType: String,
        volume: Float
    ): Boolean = withContext(Dispatchers.IO) {
        val sampleRate = extractSampleRate(mimeType)
        val (pcmOffset, pcmLength) = locatePcmPayload(bytes, mimeType)
        if (pcmLength <= 0 || pcmOffset + pcmLength > bytes.size) return@withContext false

        val lowerMime = mimeType.lowercase()
        val isRawPcmOrWav = lowerMime.contains("pcm") ||
            lowerMime.contains("l16") ||
            lowerMime.contains("wav") ||
            isRiffWaveHeader(bytes)
        if (!isRawPcmOrWav) return@withContext false

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(WRITE_CHUNK_BYTES)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeTrackRef.getAndSet(track)?.let { old ->
            runCatching { old.stop() }
            runCatching { old.release() }
        }

        try {
            track.setVolume(volume.coerceIn(0.15f, 1.0f))
            track.play()
            var offset = pcmOffset
            val end = pcmOffset + pcmLength
            while (offset < end && isActive && !stoppedFlag.get()) {
                val count = minOf(WRITE_CHUNK_BYTES, end - offset)
                val written = track.write(bytes, offset, count)
                if (written <= 0) break
                offset += written
            }
            if (isActive && !stoppedFlag.get()) {
                runCatching { track.stop() }
            }
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack playback failed: ${e.message}")
            false
        } finally {
            activeTrackRef.compareAndSet(track, null)
            runCatching { track.release() }
        }
    }

    private data class CachedAudio(val bytes: ByteArray, val mimeType: String)

    private fun buildCacheKey(
        text: String,
        voiceName: String,
        language: CoachLanguage,
        profile: VoiceProfile
    ): String {
        val raw = "${profile.name}|$voiceName|${language.name}|$text"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun cacheDir(context: Context): File = File(context.cacheDir, CACHE_DIR_NAME).apply {
        if (!exists()) mkdirs()
    }

    private suspend fun readCachedAudio(context: Context, key: String): CachedAudio? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = cacheDir(context)
                val audioFile = File(dir, "$key.bin")
                val metaFile = File(dir, "$key.mime")
                if (!audioFile.exists() || !metaFile.exists() || audioFile.length() == 0L) {
                    return@withContext null
                }
                val now = System.currentTimeMillis()
                audioFile.setLastModified(now)
                metaFile.setLastModified(now)
                CachedAudio(audioFile.readBytes(), metaFile.readText(Charsets.UTF_8).trim())
            }.getOrNull()
        }

    private suspend fun writeCachedAudio(
        context: Context,
        key: String,
        bytes: ByteArray,
        mimeType: String
    ) = withContext(Dispatchers.IO) {
        if (bytes.isEmpty() || bytes.size > MAX_SINGLE_CACHE_BYTES) return@withContext
        runCatching {
            val dir = cacheDir(context)
            File(dir, "$key.bin").writeBytes(bytes)
            File(dir, "$key.mime").writeText(mimeType, Charsets.UTF_8)
            pruneCache(dir)
        }
    }

    private fun pruneCache(dir: File) {
        val binFiles = dir.listFiles { f -> f.extension == "bin" }?.sortedBy { it.lastModified() } ?: return
        var totalBytes = binFiles.sumOf { it.length() }
        var remaining = binFiles.size
        for (file in binFiles) {
            if (remaining <= MAX_CACHE_ENTRIES && totalBytes <= MAX_CACHE_BYTES) break
            val size = file.length()
            val meta = File(dir, "${file.nameWithoutExtension}.mime")
            runCatching { file.delete() }
            runCatching { meta.delete() }
            totalBytes -= size
            remaining--
        }
    }

    private fun resolveEffectiveProfile(
        profile: VoiceProfile,
        personaMode: CoachPersonaMode
    ): VoiceProfile = if (profile == VoiceProfile.AUTO) {
        if (personaMode == CoachPersonaMode.ASSISTANT) VoiceProfile.FRIENDLY_ASSISTANT else VoiceProfile.STRICT_HEADMASTER
    } else {
        profile
    }

    private fun selectVoiceName(
        gender: VoiceGenderPreference,
        profile: VoiceProfile
    ): String = when (profile) {
        VoiceProfile.STRICT_HEADMASTER -> when (gender) {
            VoiceGenderPreference.FEMALE -> "Kore"
            VoiceGenderPreference.MALE, VoiceGenderPreference.AUTO -> "Orus"
        }
        VoiceProfile.WARM_TEACHER -> when (gender) {
            VoiceGenderPreference.FEMALE -> "Aoede"
            VoiceGenderPreference.MALE -> "Charon"
            VoiceGenderPreference.AUTO -> "Kore"
        }
        VoiceProfile.FRIENDLY_ASSISTANT -> when (gender) {
            VoiceGenderPreference.MALE -> "Puck"
            VoiceGenderPreference.FEMALE, VoiceGenderPreference.AUTO -> "Aoede"
        }
        VoiceProfile.CALM_MENTOR -> when (gender) {
            VoiceGenderPreference.FEMALE -> "Kore"
            VoiceGenderPreference.MALE, VoiceGenderPreference.AUTO -> "Charon"
        }
        VoiceProfile.AUTO -> if (gender == VoiceGenderPreference.FEMALE) "Kore" else "Fenrir"
    }

    private fun buildExpressivePrompt(
        text: String,
        language: CoachLanguage,
        profile: VoiceProfile
    ): String {
        val isBn = language != CoachLanguage.ENGLISH
        val styleDirection = when (profile) {
            VoiceProfile.STRICT_HEADMASTER -> if (isBn) {
                "Speak like a real, respected, strict yet deeply caring Bangladeshi Headmaster speaking directly to one student. Use firm authority, crisp articulation, natural breath pauses, slight warmth on praise, and zero robotic flatness."
            } else {
                "Speak like a real, firm, respected Headmaster talking directly to one student. Commanding, articulate, natural human rhythm and breath pauses, zero tolerance for excuses yet genuine underlying care."
            }
            VoiceProfile.WARM_TEACHER -> if (isBn) {
                "Speak like a warm, patient, encouraging Bangladeshi teacher mentoring a favorite student. Gentle energy, expressive natural intonation, smooth human pauses, heartfelt sincerity."
            } else {
                "Speak like a warm, patient, encouraging teacher mentoring a student. Expressive human intonation, natural warmth, calm reassuring pauses."
            }
            VoiceProfile.FRIENDLY_ASSISTANT -> if (isBn) {
                "Speak like a bright, polite, attentive human personal assistant from Bangladesh. Friendly conversational flow, natural crisp tone, helpful and respectful with smooth pacing."
            } else {
                "Speak like a friendly, polite, attentive human personal assistant. Natural conversational flow, crisp clear diction, warm helpful energy."
            }
            VoiceProfile.CALM_MENTOR -> if (isBn) {
                "Speak like a calm, grounded, thoughtful mentor guiding focus. Unhurried steady pace, soft clarity, composed breathing, soothing yet firm confidence."
            } else {
                "Speak like a calm, grounded mentor guiding deep focus. Steady unhurried rhythm, gentle clarity, reassuring quiet confidence."
            }
            VoiceProfile.AUTO -> if (isBn) {
                "Speak naturally and expressively in a realistic human tone with smooth pauses."
            } else {
                "Speak naturally and expressively in a realistic human tone with smooth pauses."
            }
        }
        return "$styleDirection Read ONLY the following text aloud naturally without adding extra commentary:\n$text"
    }

    private fun extractSampleRate(mimeType: String): Int {
        val match = SAMPLE_RATE_REGEX.find(mimeType)
        val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        return parsed?.coerceIn(8_000, 48_000) ?: DEFAULT_SAMPLE_RATE
    }

    private fun isRiffWaveHeader(bytes: ByteArray): Boolean {
        return bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
    }

    private fun locatePcmPayload(bytes: ByteArray, mimeType: String): Pair<Int, Int> {
        if (!mimeType.contains("wav", ignoreCase = true) && !isRiffWaveHeader(bytes)) {
            return 0 to (bytes.size and 1.inv())
        }
        if (bytes.size <= 44) return 0 to 0
        var i = 12
        while (i + 8 <= bytes.size) {
            val isData = bytes[i] == 'd'.code.toByte() &&
                bytes[i + 1] == 'a'.code.toByte() &&
                bytes[i + 2] == 't'.code.toByte() &&
                bytes[i + 3] == 'a'.code.toByte()
            val chunkSize = (bytes[i + 4].toInt() and 0xFF) or
                ((bytes[i + 5].toInt() and 0xFF) shl 8) or
                ((bytes[i + 6].toInt() and 0xFF) shl 16) or
                ((bytes[i + 7].toInt() and 0xFF) shl 24)
            if (isData) {
                val start = i + 8
                val avail = (bytes.size - start).coerceAtLeast(0)
                val len = if (chunkSize in 1..avail) chunkSize else avail
                return start to (len and 1.inv())
            }
            if (chunkSize <= 0) break
            i += 8 + chunkSize + (chunkSize and 1)
        }
        return 44 to ((bytes.size - 44) and 1.inv())
    }

    companion object {
        private const val TAG = "GeminiVoiceSynth"
        private const val TTS_MODEL_ID = "gemini-3.1-flash-tts-preview"
        private const val SYNTHESIS_TIMEOUT_MS = 14_000L
        private const val ERROR_COOLDOWN_MS = 5 * 60_000L
        private const val DEFAULT_SAMPLE_RATE = 24_000
        private const val WRITE_CHUNK_BYTES = 4_096
        internal const val MAX_CHUNK_CHARS = 380
        internal const val MAX_CHUNKS = 4
        private const val CACHE_DIR_NAME = "voice_cache"
        private const val MAX_CACHE_ENTRIES = 24
        private const val MAX_CACHE_BYTES = 10L * 1024L * 1024L
        private const val MAX_SINGLE_CACHE_BYTES = 2_500_000
        private val SAMPLE_RATE_REGEX = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)
        private val SENTENCE_SPLIT_REGEX = Regex("(?<=[।.!?])\\s+")

        @Volatile
        private var SHARED: GeminiVoiceSynthesizer? = null

        fun sharedInstance(): GeminiVoiceSynthesizer {
            return SHARED ?: synchronized(this) {
                SHARED ?: GeminiVoiceSynthesizer().also { SHARED = it }
            }
        }

        /**
         * Splits long replies into sentence-bounded chunks so Gemini natural voice reads
         * multi-paragraph replies fluidly instead of falling back to robotic TTS.
         */
        internal fun splitIntoChunks(
            text: String,
            maxChunkChars: Int = MAX_CHUNK_CHARS,
            maxChunks: Int = MAX_CHUNKS
        ): List<String> {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return emptyList()
            if (trimmed.length <= maxChunkChars) return listOf(trimmed)

            val sentences = trimmed.split(SENTENCE_SPLIT_REGEX).map { it.trim() }.filter { it.isNotEmpty() }
            val result = mutableListOf<String>()
            val current = StringBuilder()

            for (sentence in sentences) {
                if (result.size >= maxChunks) break
                val piece = if (sentence.length > maxChunkChars) {
                    sentence.take(maxChunkChars).trimEnd()
                } else {
                    sentence
                }
                if (current.isEmpty()) {
                    current.append(piece)
                } else if (current.length + 1 + piece.length <= maxChunkChars) {
                    current.append(' ').append(piece)
                } else {
                    result.add(current.toString())
                    current.clear()
                    if (result.size >= maxChunks) break
                    current.append(piece)
                }
            }
            if (current.isNotEmpty() && result.size < maxChunks) {
                result.add(current.toString())
            }
            return result
        }
    }
}
