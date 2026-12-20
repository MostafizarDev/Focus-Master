package com.example.coach

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.local.UserSettings
import com.example.domain.RewardIntegrityEngine
import com.example.model.CoachLanguage
import com.example.model.CoachPersonaMode
import com.example.model.VoiceGenderPreference
import com.example.model.VoiceProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.Locale

data class TtsStatus(
    val ready: Boolean = false,
    val bengaliVoiceAvailable: Boolean = false,
    val englishVoiceAvailable: Boolean = false,
    val activeLocaleTag: String = "bn-BD",
    val statusDetail: String = "Initializing speech engine..."
)

class HeadmasterTtsManager private constructor(private val appContext: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private val _status = MutableStateFlow(TtsStatus())
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    private var lastSpokenAtMillis = 0L
    private var pendingSpeechText: String? = null
    private var pendingSpeechSettings: UserSettings? = null
    private var pendingBypassCooldown: Boolean = false
    private var lastUtteranceId: String? = null
    private var activeFocusRequest: AudioFocusRequest? = null

    private val audioManager by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    init {
        tts = runCatching { TextToSpeech(appContext, this) }.getOrNull()
    }

    override fun onInit(initStatus: Int) {
        val engine = tts ?: return
        if (initStatus != TextToSpeech.SUCCESS) {
            _status.value = TtsStatus(
                ready = false,
                statusDetail = "TextToSpeech engine unavailable on this device."
            )
            return
        }
        val bnBd = Locale("bn", "BD")
        val bnIn = Locale("bn", "IN")
        val bnSupported = engine.isLanguageAvailable(bnBd) >= TextToSpeech.LANG_AVAILABLE ||
            engine.isLanguageAvailable(bnIn) >= TextToSpeech.LANG_AVAILABLE
        val enSupported = engine.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE

        val chosen = when {
            engine.isLanguageAvailable(bnBd) >= TextToSpeech.LANG_AVAILABLE -> bnBd
            engine.isLanguageAvailable(bnIn) >= TextToSpeech.LANG_AVAILABLE -> bnIn
            else -> Locale.US
        }
        engine.language = chosen
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                if (utteranceId == lastUtteranceId) {
                    abandonDuckingFocus()
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == lastUtteranceId) {
                    abandonDuckingFocus()
                }
            }
        })
        selectBestNaturalVoice(engine, chosen, VoiceGenderPreference.AUTO)
        _status.value = TtsStatus(
            ready = true,
            bengaliVoiceAvailable = bnSupported,
            englishVoiceAvailable = enSupported,
            activeLocaleTag = chosen.toLanguageTag(),
            statusDetail = if (bnSupported) {
                "Natural Bengali & English voice ready."
            } else {
                "Bengali voice pack not installed on device; using English until Bengali voice data is downloaded."
            }
        )
        val queuedText = pendingSpeechText
        val queuedSettings = pendingSpeechSettings
        val queuedBypass = pendingBypassCooldown
        pendingSpeechText = null
        pendingSpeechSettings = null
        pendingBypassCooldown = false
        if (!queuedText.isNullOrBlank() && queuedSettings != null) {
            speak(queuedText, queuedSettings, queuedBypass)
        }
    }

    fun isAudioSafeForSpeech(settings: UserSettings): Boolean {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val mode = audioManager.mode
        if (mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
        ) {
            return false
        }
        if (settings.quietHoursEnabled) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (RewardIntegrityEngine.isHourInWindow(hour, settings.quietHoursStartHour, settings.quietHoursEndHour)) {
                return false
            }
        }
        return true
    }

    fun speak(
        text: String,
        settings: UserSettings,
        forceBypassCooldown: Boolean = false,
        personaMode: CoachPersonaMode = settings.coachPersonaMode
    ): Boolean {
        if (!settings.ttsEnabled && !forceBypassCooldown) return false
        val engine = tts ?: return false
        if (!isAudioSafeForSpeech(settings) && !forceBypassCooldown) return false
        if (!_status.value.ready) {
            pendingSpeechText = text
            pendingSpeechSettings = settings
            pendingBypassCooldown = forceBypassCooldown
            return true
        }

        val now = System.currentTimeMillis()
        if (!forceBypassCooldown && now - lastSpokenAtMillis < 12_000L) return false
        lastSpokenAtMillis = now

        val desiredLocale = when (settings.ttsLanguage) {
            CoachLanguage.BENGALI -> {
                when {
                    engine.isLanguageAvailable(Locale("bn", "BD")) >= TextToSpeech.LANG_AVAILABLE -> Locale("bn", "BD")
                    engine.isLanguageAvailable(Locale("bn", "IN")) >= TextToSpeech.LANG_AVAILABLE -> Locale("bn", "IN")
                    else -> Locale.US
                }
            }
            CoachLanguage.ENGLISH -> Locale.US
            CoachLanguage.BILINGUAL -> {
                val hasBengaliChars = text.any { it in '\u0980'..'\u09FF' }
                if (hasBengaliChars && _status.value.bengaliVoiceAvailable) {
                    when {
                        engine.isLanguageAvailable(Locale("bn", "BD")) >= TextToSpeech.LANG_AVAILABLE -> Locale("bn", "BD")
                        else -> Locale("bn", "IN")
                    }
                } else {
                    Locale.US
                }
            }
        }

        return runCatching {
            engine.language = desiredLocale
            selectBestNaturalVoice(engine, desiredLocale, settings.ttsGenderPreference)

            val isBengali = desiredLocale.language == "bn"
            val effectiveProfile = when (settings.voiceProfile) {
                VoiceProfile.AUTO -> if (personaMode == CoachPersonaMode.ASSISTANT) {
                    VoiceProfile.FRIENDLY_ASSISTANT
                } else {
                    VoiceProfile.STRICT_HEADMASTER
                }
                else -> settings.voiceProfile
            }
            val (profilePace, basePitch) = when (effectiveProfile) {
                VoiceProfile.STRICT_HEADMASTER -> (if (isBengali) 0.89f else 0.93f) to 0.93f
                VoiceProfile.WARM_TEACHER -> (if (isBengali) 0.92f else 0.95f) to 1.00f
                VoiceProfile.FRIENDLY_ASSISTANT -> (if (isBengali) 0.96f else 1.00f) to 1.04f
                VoiceProfile.CALM_MENTOR -> (if (isBengali) 0.87f else 0.90f) to 0.95f
                VoiceProfile.AUTO -> (if (isBengali) 0.92f else 0.96f) to 0.98f
            }
            val baseRate = (settings.ttsSpeechRate * profilePace).coerceIn(0.62f, 1.45f)

            val spokenText = sanitizeForNaturalSpeech(text, isBengali)
            if (spokenText.isBlank()) return false

            requestDuckingFocus()
            val sentences = splitIntoExpressiveSentences(spokenText)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, settings.ttsVolume.coerceIn(0f, 1f))
            }

            if (sentences.size <= 1) {
                val (pitchDelta, rateDelta) = prosodyAdjustments(spokenText)
                engine.setPitch((basePitch + pitchDelta).coerceIn(0.80f, 1.24f))
                engine.setSpeechRate((baseRate + rateDelta).coerceIn(0.62f, 1.45f))
                val id = "fc_${now}_0"
                lastUtteranceId = id
                engine.speak(spokenText, TextToSpeech.QUEUE_FLUSH, params, id)
            } else {
                val finalId = "fc_${now}_${sentences.lastIndex}"
                lastUtteranceId = finalId
                sentences.forEachIndexed { idx, sentence ->
                    val (pitchDelta, rateDelta) = prosodyAdjustments(sentence)
                    engine.setPitch((basePitch + pitchDelta).coerceIn(0.80f, 1.24f))
                    engine.setSpeechRate((baseRate + rateDelta).coerceIn(0.62f, 1.45f))
                    val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                    engine.speak(sentence, queueMode, params, "fc_${now}_$idx")
                    if (idx < sentences.lastIndex) {
                        val pauseMs = when {
                            sentence.endsWith("!") || sentence.endsWith("?") -> 290L
                            sentence.length < 28 -> 160L
                            else -> 230L
                        }
                        engine.playSilentUtterance(pauseMs, TextToSpeech.QUEUE_ADD, "fc_pause_${now}_$idx")
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun requestDuckingFocus() {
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
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activeFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                activeFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        }
    }

    private fun prosodyAdjustments(sentence: String): Pair<Float, Float> {
        val trimmed = sentence.trim()
        val lower = trimmed.lowercase()
        val isQuestion = trimmed.endsWith("?")
        val isExclamation = trimmed.endsWith("!")
        val isEncouraging = ENCOURAGING_WORDS.any { it in lower }
        return when {
            isQuestion -> 0.06f to -0.02f
            isExclamation && isEncouraging -> 0.07f to 0.03f
            isExclamation -> 0.05f to 0.02f
            isEncouraging -> 0.03f to 0.01f
            else -> 0f to 0f
        }
    }

    private fun selectBestNaturalVoice(
        engine: TextToSpeech,
        locale: Locale,
        gender: VoiceGenderPreference
    ) {
        val voices = runCatching { engine.voices }.getOrNull() ?: return
        val matchingLocale = voices.filter { it.locale.language == locale.language }
        if (matchingLocale.isEmpty()) return

        val picked: Voice? = matchingLocale.maxByOrNull { voice ->
            var score = 0
            val lower = voice.name.lowercase()
            if (voice.locale.country.equals(locale.country, ignoreCase = true)) score += 30
            when {
                voice.quality >= Voice.QUALITY_VERY_HIGH -> score += 65
                voice.quality >= Voice.QUALITY_HIGH -> score += 45
                voice.quality >= Voice.QUALITY_NORMAL -> score += 18
            }
            // Prefer high-quality neural/network voices when Google Speech Services offers them
            if (!voice.isNetworkConnectionRequired) score += 12
            if (lower.contains("espeak") || lower.contains("pico") || lower.contains("svox")) score -= 85
            if (lower.contains("-x-") || lower.contains("neural") || lower.contains("wavenet")) score += 32
            if (lower.contains("studio") || lower.contains("journey")) score += 20

            when (gender) {
                VoiceGenderPreference.FEMALE -> {
                    if (lower.contains("female") || lower.contains("-f-") ||
                        lower.contains("ban-") || lower.contains("bnf-") || lower.contains("bnc-")
                    ) score += 48
                }
                VoiceGenderPreference.MALE -> {
                    if (lower.contains("male") || lower.contains("-m-") ||
                        lower.contains("bab-") || lower.contains("bnm-") || lower.contains("bnd-") || lower.contains("bnx-")
                    ) score += 48
                }
                VoiceGenderPreference.AUTO -> Unit
            }
            score
        }
        if (picked != null) {
            runCatching { engine.voice = picked }
        }
    }

    fun stop() {
        pendingSpeechText = null
        pendingSpeechSettings = null
        pendingBypassCooldown = false
        lastUtteranceId = null
        abandonDuckingFocus()
        runCatching { tts?.stop() }
    }

    companion object {
        @Volatile
        private var INSTANCE: HeadmasterTtsManager? = null

        private val ENCOURAGING_WORDS = listOf(
            "শাবাশ", "চমৎকার", "দারুণ", "অসাধারণ", "ভালো", "অভিনন্দন",
            "shabash", "great", "awesome", "well done", "excellent", "proud", "darun", "chomotkar"
        )
        private val URL_REGEX = Regex("https?://\\S+")
        private val SENTENCE_SPLIT_REGEX = Regex("(?<=[।.!?])\\s+")

        fun getInstance(context: Context): HeadmasterTtsManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: HeadmasterTtsManager(context.applicationContext).also { INSTANCE = it }
            }
        }

        internal fun splitIntoExpressiveSentences(text: String): List<String> {
            return text.split(SENTENCE_SPLIT_REGEX)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(18)
        }

        /**
         * Cleans UI formatting characters, URLs, and emojis, and expands shorthand units
         * so both Gemini TTS and on-device TTS read fluidly like a real teacher.
         */
        fun sanitizeForNaturalSpeech(raw: String, preferBengali: Boolean): String {
            var out = raw
                .replace(URL_REGEX, "")
                .replace("•", ", ")
                .replace("*", "")
                .replace("`", "")
                .replace("#", "")
                .replace("✓", "")
                .replace("→", ", ")
                .replace("->", ", ")
                .replace("—", ", ")
                .replace("|", ", ")
                .replace("\r\n", "\n")
                .replace("\n", ". ")

            out = out.replace(Regex("(\\d+)\\s*/\\s*(\\d+)")) { match ->
                val a = match.groupValues[1]
                val b = match.groupValues[2]
                if (preferBengali) "$b এর মধ্যে $a" else "$a out of $b"
            }

            out = out.replace(Regex("\\b(\\d+)h\\b")) { match ->
                val hrs = match.groupValues[1]
                if (preferBengali) "$hrs ঘণ্টা" else "$hrs hours"
            }

            out = out.replace(Regex("\\b(\\d+)m\\b")) { match ->
                val mins = match.groupValues[1]
                if (preferBengali) "$mins মিনিট" else "$mins minutes"
            }

            out = stripDecorativeSymbols(out)

            // Collapse repeated punctuation/spaces into crisp human pauses
            out = out
                .replace(Regex("\\s*,\\s*,+"), ", ")
                .replace(Regex("\\.\\s*\\.+"), ".")
                .replace(Regex("\\s{2,}"), " ")
                .trim()

            return out
        }

        private fun stripDecorativeSymbols(input: String): String {
            val sb = StringBuilder(input.length)
            var i = 0
            while (i < input.length) {
                val cp = input.codePointAt(i)
                val count = Character.charCount(cp)
                val type = Character.getType(cp)
                val isBengali = cp in 0x0980..0x09FF
                val isSkip = !isBengali && (
                    type == Character.OTHER_SYMBOL.toInt() ||
                        cp == 0xFE0F ||
                        cp == 0xFE0E ||
                        cp == 0x200D
                    )
                if (isSkip) {
                    sb.append(' ')
                } else {
                    sb.appendCodePoint(cp)
                }
                i += count
            }
            return sb.toString()
        }
    }
}
