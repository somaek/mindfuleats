package com.mindfulpace.app.timer

import com.mindfulpace.app.data.backup.BackupSettings
import com.mindfulpace.app.data.backup.MindfulPaceBackup
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimerSoundPlayerTest {

    @Test
    fun `prefer notification stream picks notification when ringer normal and volume nonzero`() {
        val stream = TimerSoundPlayer.choosePlaybackStream(
            preferNotificationStream = true,
            isRingerNormal = true,
            notificationVolume = 4,
            mediaVolume = 8
        )
        assertEquals(PlaybackStream.NOTIFICATION, stream)
    }

    @Test
    fun `prefer notification stream falls back to media when ringer on vibrate and media audible`() {
        val stream = TimerSoundPlayer.choosePlaybackStream(
            preferNotificationStream = true,
            isRingerNormal = false,
            notificationVolume = 0,
            mediaVolume = 5
        )
        assertEquals(PlaybackStream.MEDIA, stream)
    }

    @Test
    fun `built-in bowl falls back to notification stream when media volume is zero`() {
        val stream = TimerSoundPlayer.choosePlaybackStream(
            preferNotificationStream = false,
            isRingerNormal = true,
            notificationVolume = 6,
            mediaVolume = 0
        )
        assertEquals(PlaybackStream.NOTIFICATION, stream)
    }

    @Test
    fun `all muted keeps preferred stream without throwing`() {
        val notifPreferred = TimerSoundPlayer.choosePlaybackStream(
            preferNotificationStream = true,
            isRingerNormal = false,
            notificationVolume = 0,
            mediaVolume = 0
        )
        val mediaPreferred = TimerSoundPlayer.choosePlaybackStream(
            preferNotificationStream = false,
            isRingerNormal = false,
            notificationVolume = 0,
            mediaVolume = 0
        )
        assertEquals(PlaybackStream.NOTIFICATION, notifPreferred)
        assertEquals(PlaybackStream.MEDIA, mediaPreferred)
    }

    @Test
    fun `backup settings deserialize legacy json without timerSoundUri and round-trip custom uri`() {
        val json = Json { ignoreUnknownKeys = true }

        val legacyJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMs": 1700000000000,
              "settings": {
                "dailyWaterGoalOz": 64,
                "checkInStartHour": 8,
                "checkInEndHour": 18,
                "phase1Minutes": 10,
                "pauseMinutes": 5,
                "phase3Minutes": 10,
                "hourlyHungerNotifications": true,
                "hydrationPaceNotifications": true,
                "timerChimeEnabled": true,
                "hapticFeedbackEnabled": true,
                "themeMode": "SYSTEM"
              }
            }
        """.trimIndent()

        val legacyBackup = json.decodeFromString<MindfulPaceBackup>(legacyJson)
        assertNull(legacyBackup.settings?.timerSoundUri)

        val customUri = "content://media/internal/audio/media/42"
        val updatedBackup = legacyBackup.copy(
            settings = legacyBackup.settings?.copy(timerSoundUri = customUri)
        )
        val encoded = json.encodeToString(updatedBackup)
        val decoded = json.decodeFromString<MindfulPaceBackup>(encoded)
        assertEquals(customUri, decoded.settings?.timerSoundUri)
    }
}
