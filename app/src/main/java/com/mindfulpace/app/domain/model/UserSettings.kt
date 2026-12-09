package com.mindfulpace.app.domain.model

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("Follow System");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

data class UserSettings(
    val dailyWaterGoalOz: Int = 64,
    val checkInStartHour: Int = 8,
    val checkInEndHour: Int = 18,
    val phase1Minutes: Int = 10,
    val pauseMinutes: Int = 5,
    val phase3Minutes: Int = 10,
    val hourlyHungerNotifications: Boolean = true,
    val hydrationPaceNotifications: Boolean = true,
    val timerChimeEnabled: Boolean = true,
    val timerSoundUri: String? = null,
    val hapticFeedbackEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
) {
    val checkInHours: List<Int>
        get() {
            val safeStart = checkInStartHour.coerceIn(0, 22)
            val safeEnd = checkInEndHour.coerceIn(safeStart + 1, 23)
            return (safeStart..safeEnd).toList()
        }
}
