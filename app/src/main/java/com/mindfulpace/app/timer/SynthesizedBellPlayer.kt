package com.mindfulpace.app.timer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes a serene singing-bowl / zen bell tone purely in PCM audio
 * using Android's AudioTrack — zero external audio asset files required.
 */
object SynthesizedBellPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private const val SAMPLE_RATE = 44100

    fun playSingingBowlChime(isCompletion: Boolean = false) {
        scope.launch {
            runCatching {
                val durationSeconds = if (isCompletion) 2.8 else 2.3
                val numSamples = (SAMPLE_RATE * durationSeconds).toInt()
                val samples = ShortArray(numSamples)

                // Singing bowl fundamental + gentle harmonic partials
                val f0 = if (isCompletion) 432.0 else 396.0
                val f1 = f0 * 2.0        // soft octave warmth
                val f2 = f0 * 2.756      // characteristic bowl shimmer partial
                val attackSamples = (SAMPLE_RATE * 0.025).toInt() // 25ms soft mallet attack

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val attackEnv = if (i < attackSamples) {
                        i.toDouble() / attackSamples
                    } else {
                        1.0
                    }

                    // Smooth exponential decay with faster decay on upper harmonics
                    val fundamental = sin(2.0 * PI * f0 * t) * exp(-1.35 * t) * 0.65
                    val octave = sin(2.0 * PI * f1 * t) * exp(-2.2 * t) * 0.22
                    val shimmer = sin(2.0 * PI * f2 * t) * exp(-3.4 * t) * 0.11

                    // Very subtle singing bowl beat modulation (~1.4 Hz)
                    val shimmerMod = 0.92 + 0.08 * sin(2.0 * PI * 1.4 * t)

                    val mixed = (fundamental + octave + shimmer) * attackEnv * shimmerMod * 0.55
                    val clamped = mixed.coerceIn(-1.0, 1.0)
                    samples[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }

                val bufferSizeBytes = numSamples * 2
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val audioFormat = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val track = AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(audioFormat)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .build()

                try {
                    track.write(samples, 0, samples.size)
                    track.play()
                    delay((durationSeconds * 1000).toLong() + 150L)
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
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

            // Soft, calm two-pulse wave (never startling)
            val timings = longArrayOf(0L, 90L, 140L, 110L)
            val amplitudes = intArrayOf(0, 75, 0, 55)
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createOneShot(110L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        }
    }
}
