package com.mindfulpace.app.timer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class PlaybackStream {
    NOTIFICATION,
    MEDIA
}

/**
 * Coordinates playback and title resolution for the meal timer alert sound,
 * supporting both the built-in synthesized Singing Bowl (when soundUriString is null)
 * and any device notification ringtone chosen via Android's RingtonePicker.
 */
object TimerSoundPlayer {
    private const val TAG = "TimerSoundPlayer"
    const val BUILT_IN_SOUND_LABEL = "Singing Bowl (Built-in)"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val ringtoneLock = Any()

    @Volatile
    private var activeRingtone: Ringtone? = null
    private var activeRingtoneJob: Job? = null

    internal fun choosePlaybackStream(
        preferNotificationStream: Boolean,
        isRingerNormal: Boolean,
        notificationVolume: Int,
        mediaVolume: Int
    ): PlaybackStream {
        val notifAudible = isRingerNormal && notificationVolume > 0
        val mediaAudible = mediaVolume > 0
        return if (preferNotificationStream) {
            when {
                notifAudible -> PlaybackStream.NOTIFICATION
                mediaAudible -> PlaybackStream.MEDIA
                else -> PlaybackStream.NOTIFICATION
            }
        } else {
            when {
                mediaAudible -> PlaybackStream.MEDIA
                notifAudible -> PlaybackStream.NOTIFICATION
                else -> PlaybackStream.MEDIA
            }
        }
    }

    fun selectPlaybackAudioAttributes(
        context: Context?,
        preferNotificationStream: Boolean
    ): AudioAttributes {
        val audioManager = context?.applicationContext
            ?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        val stream = if (audioManager != null) {
            choosePlaybackStream(
                preferNotificationStream = preferNotificationStream,
                isRingerNormal = audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL,
                notificationVolume = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION),
                mediaVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            )
        } else if (preferNotificationStream) {
            PlaybackStream.NOTIFICATION
        } else {
            PlaybackStream.MEDIA
        }

        return when (stream) {
            PlaybackStream.NOTIFICATION -> AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            PlaybackStream.MEDIA -> AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        }
    }

    fun stopAll() {
        SynthesizedBellPlayer.stop()
        activeRingtoneJob?.cancel()
        synchronized(ringtoneLock) {
            runCatching { activeRingtone?.stop() }
            activeRingtone = null
        }
    }

    fun playTimerSound(
        context: Context,
        soundUriString: String?,
        isCompletion: Boolean = false
    ) {
        val appContext = context.applicationContext
        stopAll()

        if (soundUriString.isNullOrBlank()) {
            SynthesizedBellPlayer.playSingingBowlChime(
                context = appContext,
                isCompletion = isCompletion
            )
            return
        }

        activeRingtoneJob = scope.launch {
            try {
                val requestedUri = runCatching { Uri.parse(soundUriString) }.getOrNull()
                val ringtone = requestedUri?.let {
                    RingtoneManager.getRingtone(appContext, it)
                } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let {
                    RingtoneManager.getRingtone(appContext, it)
                }

                if (ringtone == null) {
                    SynthesizedBellPlayer.playSingingBowlChime(
                        context = appContext,
                        isCompletion = isCompletion
                    )
                    return@launch
                }

                ringtone.audioAttributes = selectPlaybackAudioAttributes(
                    context = appContext,
                    preferNotificationStream = true
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone.isLooping = false
                }

                synchronized(ringtoneLock) {
                    runCatching { activeRingtone?.stop() }
                    activeRingtone = ringtone
                }
                ringtone.play()
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to play custom notification sound; falling back to Singing Bowl", t)
                SynthesizedBellPlayer.playSingingBowlChime(
                    context = appContext,
                    isCompletion = isCompletion
                )
            }
        }
    }

    fun resolveSoundTitle(context: Context, soundUriString: String?): String {
        if (soundUriString.isNullOrBlank()) {
            return BUILT_IN_SOUND_LABEL
        }
        val appContext = context.applicationContext
        return runCatching {
            val uri = Uri.parse(soundUriString)
            RingtoneManager.getRingtone(appContext, uri)
                ?.getTitle(appContext)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }.getOrNull() ?: "Device Notification Sound"
    }
}
