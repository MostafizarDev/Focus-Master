package com.example.focus

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class FocusSoundMode(val label: String) {
    RAIN("Rain"),
    WHITE_NOISE("White"),
    BROWN_NOISE("Deep")
}

/**
 * Lightweight zero-asset ambient rain / soft white noise / warm brown noise generator for Focus sessions.
 * Safe in headless/Robolectric environments via defensive runCatching guards.
 */
object FocusAmbientSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _soundMode = MutableStateFlow(FocusSoundMode.RAIN)
    val soundMode: StateFlow<FocusSoundMode> = _soundMode.asStateFlow()

    fun setMode(mode: FocusSoundMode) {
        _soundMode.value = mode
    }

    fun cycleMode() {
        val entries = FocusSoundMode.entries
        val next = (entries.indexOf(_soundMode.value) + 1) % entries.size
        _soundMode.value = entries[next]
    }

    fun toggle() {
        if (_isPlaying.value) stop() else start()
    }

    fun start() {
        if (_isPlaying.value) return
        _isPlaying.value = true
        playJob?.cancel()
        playJob = scope.launch {
            runCatching {
                val sampleRate = 16_000
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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

                audioTrack = track
                track.play()

                val pcm = ShortArray(1024)
                var brown = 0.0
                var smooth = 0.0
                var fade = 0.0
                var phase = 0.0
                val rng = Random(System.currentTimeMillis())

                while (isActive && _isPlaying.value) {
                    val mode = _soundMode.value
                    for (i in pcm.indices) {
                        val white = rng.nextDouble(-1.0, 1.0)
                        val sampleDouble = when (mode) {
                            FocusSoundMode.RAIN -> {
                                brown = (brown + 0.025 * white).coerceIn(-1.0, 1.0) * 0.992
                                phase += (2.0 * PI * 0.14) / sampleRate
                                if (phase > 2.0 * PI) phase -= 2.0 * PI
                                val swell = 0.72 + 0.28 * sin(phase)
                                val mixed = brown * 0.85 + white * 0.04
                                smooth = smooth * 0.78 + mixed * 0.22
                                smooth * swell * 9500.0
                            }
                            FocusSoundMode.WHITE_NOISE -> {
                                // Gentle low-pass filtered white noise (non-harsh)
                                smooth = smooth * 0.52 + white * 0.48
                                smooth * 4200.0
                            }
                            FocusSoundMode.BROWN_NOISE -> {
                                // Deep warm steady rumble
                                brown = (brown + 0.02 * white).coerceIn(-1.0, 1.0) * 0.995
                                smooth = smooth * 0.88 + brown * 0.12
                                smooth * 13500.0
                            }
                        }
                        fade = (fade + 0.0004).coerceAtMost(1.0)
                        val sample = (sampleDouble * fade).toInt().coerceIn(-32767, 32767)
                        pcm[i] = sample.toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                }
            }
            cleanupTrack()
        }
    }

    fun stop() {
        _isPlaying.value = false
        playJob?.cancel()
        playJob = null
        cleanupTrack()
    }

    private fun cleanupTrack() {
        runCatching {
            audioTrack?.let {
                if (it.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    it.stop()
                }
                it.release()
            }
        }
        audioTrack = null
    }
}
