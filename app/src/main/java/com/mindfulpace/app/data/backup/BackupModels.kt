package com.mindfulpace.app.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class MindfulPaceBackup(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val settings: BackupSettings? = null,
    val dailyLogs: List<BackupDailyLog> = emptyList(),
    val hungerEntries: List<BackupHungerEntry> = emptyList(),
    val waterLogs: List<BackupWaterLog> = emptyList(),
    val meals: List<BackupMeal> = emptyList()
)

@Serializable
data class BackupSettings(
    val dailyWaterGoalOz: Int,
    val checkInStartHour: Int,
    val checkInEndHour: Int,
    val phase1Minutes: Int,
    val pauseMinutes: Int,
    val phase3Minutes: Int,
    val hourlyHungerNotifications: Boolean,
    val hydrationPaceNotifications: Boolean,
    val timerChimeEnabled: Boolean,
    val timerSoundUri: String? = null,
    val hapticFeedbackEnabled: Boolean,
    val themeMode: String
)

@Serializable
data class BackupDailyLog(
    val date: String,
    val waterGoalOz: Int,
    val note: String = "",
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupHungerEntry(
    val date: String,
    val hour: Int,
    val rating: Int,
    val loggedAtEpochMs: Long
)

@Serializable
data class BackupWaterLog(
    val date: String,
    val amountOz: Int,
    val loggedAtEpochMs: Long
)

@Serializable
data class BackupMeal(
    val date: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val durationSeconds: Int,
    val startHunger: Int?,
    val endHunger: Int?,
    val pauseCompleted: Boolean,
    val finishedPhase3: Boolean,
    val tags: List<String> = emptyList()
)

data class BackupImportSummary(
    val dailyLogsCount: Int,
    val hungerEntriesCount: Int,
    val waterLogsCount: Int,
    val mealsCount: Int
)
