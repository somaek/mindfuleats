package com.mindfulpace.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.mindfulpace.app.data.local.DailyLogEntity
import com.mindfulpace.app.data.local.HungerEntryEntity
import com.mindfulpace.app.data.local.MealEntity
import com.mindfulpace.app.data.local.MindfulPaceDatabase
import com.mindfulpace.app.data.local.WaterLogEntity
import com.mindfulpace.app.data.preferences.SettingsDataStore
import com.mindfulpace.app.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupManager(
    private val context: Context,
    private val database: MindfulPaceDatabase,
    private val settingsDataStore: SettingsDataStore
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val settings = settingsDataStore.getSettings()
        val dailyLogs = database.dailyLogDao().getAll()
        val hungerEntries = database.hungerDao().getAll()
        val waterLogs = database.waterDao().getAll()
        val meals = database.mealDao().getAll()

        val backup = MindfulPaceBackup(
            schemaVersion = 1,
            exportedAtEpochMs = System.currentTimeMillis(),
            settings = BackupSettings(
                dailyWaterGoalOz = settings.dailyWaterGoalOz,
                checkInStartHour = settings.checkInStartHour,
                checkInEndHour = settings.checkInEndHour,
                phase1Minutes = settings.phase1Minutes,
                pauseMinutes = settings.pauseMinutes,
                phase3Minutes = settings.phase3Minutes,
                hourlyHungerNotifications = settings.hourlyHungerNotifications,
                hydrationPaceNotifications = settings.hydrationPaceNotifications,
                timerChimeEnabled = settings.timerChimeEnabled,
                timerSoundUri = settings.timerSoundUri,
                hapticFeedbackEnabled = settings.hapticFeedbackEnabled,
                themeMode = settings.themeMode.name
            ),
            dailyLogs = dailyLogs.map {
                BackupDailyLog(
                    date = it.date,
                    waterGoalOz = it.waterGoalOz,
                    note = it.note,
                    updatedAtEpochMs = it.updatedAtEpochMs
                )
            },
            hungerEntries = hungerEntries.map {
                BackupHungerEntry(
                    date = it.date,
                    hour = it.hour,
                    rating = it.rating,
                    loggedAtEpochMs = it.loggedAtEpochMs
                )
            },
            waterLogs = waterLogs.map {
                BackupWaterLog(
                    date = it.date,
                    amountOz = it.amountOz,
                    loggedAtEpochMs = it.loggedAtEpochMs
                )
            },
            meals = meals.map {
                BackupMeal(
                    date = it.date,
                    startedAtEpochMs = it.startedAtEpochMs,
                    endedAtEpochMs = it.endedAtEpochMs,
                    durationSeconds = it.durationSeconds,
                    startHunger = it.startHunger,
                    endHunger = it.endHunger,
                    pauseCompleted = it.pauseCompleted,
                    finishedPhase3 = it.finishedPhase3,
                    tags = it.tags
                )
            }
        )
        json.encodeToString(backup)
    }

    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val content = exportToJson()
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Could not open destination file.")
        }
    }

    suspend fun importFromUri(uri: Uri): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Could not read selected file.")
            importFromJson(raw)
        }
    }

    suspend fun importFromJson(rawJson: String): BackupImportSummary = withContext(Dispatchers.IO) {
        val backup = json.decodeFromString<MindfulPaceBackup>(rawJson)

        database.withTransaction {
            database.dailyLogDao().deleteAll()
            database.hungerDao().deleteAll()
            database.waterDao().deleteAll()
            database.mealDao().deleteAll()

            if (backup.dailyLogs.isNotEmpty()) {
                database.dailyLogDao().upsertAll(
                    backup.dailyLogs.map {
                        DailyLogEntity(
                            date = it.date,
                            waterGoalOz = it.waterGoalOz.coerceIn(16, 200),
                            note = it.note,
                            updatedAtEpochMs = it.updatedAtEpochMs
                        )
                    }
                )
            }
            if (backup.hungerEntries.isNotEmpty()) {
                database.hungerDao().upsertAll(
                    backup.hungerEntries.map {
                        HungerEntryEntity(
                            date = it.date,
                            hour = it.hour.coerceIn(0, 23),
                            rating = it.rating.coerceIn(0, 5),
                            loggedAtEpochMs = it.loggedAtEpochMs
                        )
                    }
                )
            }
            if (backup.waterLogs.isNotEmpty()) {
                database.waterDao().insertAll(
                    backup.waterLogs.map {
                        WaterLogEntity(
                            date = it.date,
                            amountOz = it.amountOz.coerceAtLeast(1),
                            loggedAtEpochMs = it.loggedAtEpochMs
                        )
                    }
                )
            }
            if (backup.meals.isNotEmpty()) {
                database.mealDao().insertAll(
                    backup.meals.map {
                        MealEntity(
                            date = it.date,
                            startedAtEpochMs = it.startedAtEpochMs,
                            endedAtEpochMs = it.endedAtEpochMs,
                            durationSeconds = it.durationSeconds.coerceAtLeast(0),
                            startHunger = it.startHunger?.coerceIn(0, 5),
                            endHunger = it.endHunger?.coerceIn(0, 5),
                            pauseCompleted = it.pauseCompleted,
                            finishedPhase3 = it.finishedPhase3,
                            tags = it.tags
                        )
                    }
                )
            }
        }

        backup.settings?.let { importedSettings ->
            settingsDataStore.updateSettings {
                it.copy(
                    dailyWaterGoalOz = importedSettings.dailyWaterGoalOz,
                    checkInStartHour = importedSettings.checkInStartHour,
                    checkInEndHour = importedSettings.checkInEndHour,
                    phase1Minutes = importedSettings.phase1Minutes,
                    pauseMinutes = importedSettings.pauseMinutes,
                    phase3Minutes = importedSettings.phase3Minutes,
                    hourlyHungerNotifications = importedSettings.hourlyHungerNotifications,
                    hydrationPaceNotifications = importedSettings.hydrationPaceNotifications,
                    timerChimeEnabled = importedSettings.timerChimeEnabled,
                    timerSoundUri = importedSettings.timerSoundUri,
                    hapticFeedbackEnabled = importedSettings.hapticFeedbackEnabled,
                    themeMode = ThemeMode.fromName(importedSettings.themeMode)
                )
            }
        }

        BackupImportSummary(
            dailyLogsCount = backup.dailyLogs.size,
            hungerEntriesCount = backup.hungerEntries.size,
            waterLogsCount = backup.waterLogs.size,
            mealsCount = backup.meals.size
        )
    }
}
