package com.mindfulpace.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mindfulpace.app.domain.model.ThemeMode
import com.mindfulpace.app.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mindful_pace_settings"
)

class SettingsDataStore(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    private object Keys {
        val DAILY_WATER_GOAL_OZ = intPreferencesKey("daily_water_goal_oz")
        val CHECK_IN_START_HOUR = intPreferencesKey("check_in_start_hour")
        val CHECK_IN_END_HOUR = intPreferencesKey("check_in_end_hour")
        val PHASE_1_MINUTES = intPreferencesKey("phase_1_minutes")
        val PAUSE_MINUTES = intPreferencesKey("pause_minutes")
        val PHASE_3_MINUTES = intPreferencesKey("phase_3_minutes")
        val HOURLY_HUNGER_NOTIFICATIONS = booleanPreferencesKey("hourly_hunger_notifications")
        val HYDRATION_PACE_NOTIFICATIONS = booleanPreferencesKey("hydration_pace_notifications")
        val TIMER_CHIME_ENABLED = booleanPreferencesKey("timer_chime_enabled")
        val TIMER_SOUND_URI = stringPreferencesKey("timer_sound_uri")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_WATER_NUDGE_EPOCH_MS = longPreferencesKey("last_water_nudge_epoch_ms")
        val NOTIFICATION_BANNER_DISMISSED = booleanPreferencesKey("notification_banner_dismissed")
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data.map { prefs ->
        UserSettings(
            dailyWaterGoalOz = (prefs[Keys.DAILY_WATER_GOAL_OZ] ?: 64).coerceIn(16, 200),
            checkInStartHour = (prefs[Keys.CHECK_IN_START_HOUR] ?: 8).coerceIn(5, 18),
            checkInEndHour = (prefs[Keys.CHECK_IN_END_HOUR] ?: 18).coerceIn(10, 23),
            phase1Minutes = (prefs[Keys.PHASE_1_MINUTES] ?: 10).coerceIn(1, 45),
            pauseMinutes = (prefs[Keys.PAUSE_MINUTES] ?: 5).coerceIn(1, 30),
            phase3Minutes = (prefs[Keys.PHASE_3_MINUTES] ?: 10).coerceIn(1, 45),
            hourlyHungerNotifications = prefs[Keys.HOURLY_HUNGER_NOTIFICATIONS] ?: true,
            hydrationPaceNotifications = prefs[Keys.HYDRATION_PACE_NOTIFICATIONS] ?: true,
            timerChimeEnabled = prefs[Keys.TIMER_CHIME_ENABLED] ?: true,
            timerSoundUri = prefs[Keys.TIMER_SOUND_URI]?.takeIf { it.isNotBlank() },
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE])
        )
    }

    val notificationBannerDismissedFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATION_BANNER_DISMISSED] ?: false
    }

    suspend fun getSettings(): UserSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        dataStore.edit { prefs ->
            val current = UserSettings(
                dailyWaterGoalOz = prefs[Keys.DAILY_WATER_GOAL_OZ] ?: 64,
                checkInStartHour = prefs[Keys.CHECK_IN_START_HOUR] ?: 8,
                checkInEndHour = prefs[Keys.CHECK_IN_END_HOUR] ?: 18,
                phase1Minutes = prefs[Keys.PHASE_1_MINUTES] ?: 10,
                pauseMinutes = prefs[Keys.PAUSE_MINUTES] ?: 5,
                phase3Minutes = prefs[Keys.PHASE_3_MINUTES] ?: 10,
                hourlyHungerNotifications = prefs[Keys.HOURLY_HUNGER_NOTIFICATIONS] ?: true,
                hydrationPaceNotifications = prefs[Keys.HYDRATION_PACE_NOTIFICATIONS] ?: true,
                timerChimeEnabled = prefs[Keys.TIMER_CHIME_ENABLED] ?: true,
                timerSoundUri = prefs[Keys.TIMER_SOUND_URI]?.takeIf { it.isNotBlank() },
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
                themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE])
            )
            val updated = transform(current)
            val start = updated.checkInStartHour.coerceIn(5, 21)
            val end = updated.checkInEndHour.coerceIn(start + 1, 23)
            prefs[Keys.DAILY_WATER_GOAL_OZ] = updated.dailyWaterGoalOz.coerceIn(16, 200)
            prefs[Keys.CHECK_IN_START_HOUR] = start
            prefs[Keys.CHECK_IN_END_HOUR] = end
            prefs[Keys.PHASE_1_MINUTES] = updated.phase1Minutes.coerceIn(1, 45)
            prefs[Keys.PAUSE_MINUTES] = updated.pauseMinutes.coerceIn(1, 30)
            prefs[Keys.PHASE_3_MINUTES] = updated.phase3Minutes.coerceIn(1, 45)
            prefs[Keys.HOURLY_HUNGER_NOTIFICATIONS] = updated.hourlyHungerNotifications
            prefs[Keys.HYDRATION_PACE_NOTIFICATIONS] = updated.hydrationPaceNotifications
            prefs[Keys.TIMER_CHIME_ENABLED] = updated.timerChimeEnabled
            val sanitizedUri = updated.timerSoundUri?.takeIf { it.isNotBlank() }
            if (sanitizedUri == null) {
                prefs.remove(Keys.TIMER_SOUND_URI)
            } else {
                prefs[Keys.TIMER_SOUND_URI] = sanitizedUri
            }
            prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = updated.hapticFeedbackEnabled
            prefs[Keys.THEME_MODE] = updated.themeMode.name
        }
    }

    suspend fun getLastWaterNudgeEpochMs(): Long =
        dataStore.data.first()[Keys.LAST_WATER_NUDGE_EPOCH_MS] ?: 0L

    suspend fun setLastWaterNudgeEpochMs(epochMs: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_WATER_NUDGE_EPOCH_MS] = epochMs
        }
    }

    suspend fun setNotificationBannerDismissed(dismissed: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_BANNER_DISMISSED] = dismissed
        }
    }
}
