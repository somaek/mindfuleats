package com.mindfulpace.app.timer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes a serene singing-bowl / zen bell tone purely in PCM audio
 * using Android's AudioTrack in MODE_STREAM with USAGE_MEDIA — zero external
 * audio asset files required, reliable across all Android devices and even
 * when the phone ringer is set to Vibrate.
 */
object SynthesizedBellPlayer {
    private const val TAG = "SynthesizedBellPlayer"
    private const val SAMPLE_RATE = 44100

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activePlaybackJob: Job? = null

    fun stop() {
        activePlaybackJob?.cancel()
    }

    fun playSingingBowlChime(
        context: Context? = null,
        isCompletion: Boolean = false
    ) {
        activePlaybackJob?.cancel()
        activePlaybackJob = scope.launch {
            val audioManager = context?.applicationContext
                ?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val audioAttributes = TimerSoundPlayer.selectPlaybackAudioAttributes(
                context = context,
                preferNotificationStream = false
            )

            val focusRequest = audioManager?.let {
                AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(audioAttributes)
                    .setAcceptsDelayedFocusGain(false)
                    .setOnAudioFocusChangeListener { }
                    .build()
            }

            try {
                if (audioManager != null && focusRequest != null) {
                    audioManager.requestAudioFocus(focusRequest)
                }

                val samples = synthesizeBowlSamples(isCompletion = isCompletion)
                val minBufferBytes = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBufferBytes <= 0) {
                    Log.w(TAG, "Invalid AudioTrack minBufferSize: $minBufferBytes")
                    return@launch
                }

                val bufferSizeBytes = maxOf(minBufferBytes * 2, 8192)
                val audioFormat = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val track = AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(audioFormat)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .build()

                if (track.state != AudioTrack.STATE_INITIALIZED) {
                    Log.w(TAG, "AudioTrack failed to initialize (state=${track.state})")
                    track.release()
                    return@launch
                }

                try {
                    track.setVolume(AudioTrack.getMaxVolume())
                    track.play()

                    // Stream PCM audio in chunks so cancellation is responsive
                    val chunkSize = 4096
                    var offset = 0
                    while (offset < samples.size && isActive) {
                        val count = minOf(chunkSize, samples.size - offset)
                        val written = track.write(
                            samples,
                            offset,
                            count,
                            AudioTrack.WRITE_BLOCKING
                        )
                        if (written < 0) {
                            Log.w(TAG, "AudioTrack.write failed with code $written")
                            break
                        }
                        offset += written
                    }

                    // Write short silent tail so hardware FIFO finishes draining cleanly
                    if (isActive) {
                        val silentTail = ShortArray(SAMPLE_RATE / 4) // 250ms silence
                        track.write(silentTail, 0, silentTail.size, AudioTrack.WRITE_BLOCKING)
                    }
                } finally {
                    runCatching { track.pause() }
                    runCatching { track.flush() }
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to play singing bowl chime", t)
            } finally {
                if (audioManager != null && focusRequest != null) {
                    runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
                }
            }
        }
    }

    internal fun synthesizeBowlSamples(isCompletion: Boolean): ShortArray {
        val durationSeconds = if (isCompletion) 2.8 else 2.2
        val numSamples = (SAMPLE_RATE * durationSeconds).toInt()
        val samples = ShortArray(numSamples)

        // 528 Hz sits squarely in the warm, clear sweet spot of smartphone speakers
        val f0 = 528.0
        val f1 = f0 * 2.0        // 1056 Hz warm octave
        val f2 = f0 * 2.756      // 1455 Hz singing-bowl shimmer overtone
        val secondStrikeDelay = 0.42 // gentle second harmonic chime for meal completion
        val fCompletion = 660.0  // major third interval above 528 Hz (calm resolution)
        val attackSamples = (SAMPLE_RATE * 0.015).toInt() // 15ms soft felt-mallet attack

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attackEnv = if (i < attackSamples) {
                i.toDouble() / attackSamples
            } else {
                1.0
            }

            // Smooth exponential decay with natural faster decay on higher partials
            val fundamental = sin(2.0 * PI * f0 * t) * exp(-1.35 * t) * 0.62
            val octave = sin(2.0 * PI * f1 * t) * exp(-2.1 * t) * 0.26
            val shimmer = sin(2.0 * PI * f2 * t) * exp(-3.2 * t) * 0.14
            val shimmerMod = 0.93 + 0.07 * sin(2.0 * PI * 1.6 * t)

            var signal = (fundamental + octave + shimmer) * attackEnv * shimmerMod

            if (isCompletion && t >= secondStrikeDelay) {
                val t2 = t - secondStrikeDelay
                val attack2 = (t2 / 0.015).coerceIn(0.0, 1.0)
                val secondBell = (
                    sin(2.0 * PI * fCompletion * t2) * exp(-1.5 * t2) * 0.48 +
                        sin(2.0 * PI * (fCompletion * 2.0) * t2) * exp(-2.4 * t2) * 0.18
                    ) * attack2
                signal = (signal * 0.72) + secondBell
            }

            // Smooth 50ms fade-out at end to guarantee zero click
            val remainingSamples = numSamples - 1 - i
            val fadeOutSamples = (SAMPLE_RATE * 0.05).toInt()
            val fadeOutEnv = if (remainingSamples < fadeOutSamples) {
                remainingSamples.toDouble() / fadeOutSamples
            } else {
                1.0
            }

            val scaled = (signal * fadeOutEnv * 0.85).coerceIn(-1.0, 1.0)
            samples[i] = (scaled * Short.MAX_VALUE).toInt().toShort()
        }

        return samples
    }

    fun playGentleHaptic(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            val timings = longArrayOf(0L, 90L, 140L, 110L)
            val amplitudes = intArrayOf(0, 95, 0, 75)
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createOneShot(120L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        }
    }
}
