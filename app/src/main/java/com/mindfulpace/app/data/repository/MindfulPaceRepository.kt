package com.mindfulpace.app.data.repository

import android.net.Uri
import com.mindfulpace.app.data.backup.BackupImportSummary
import com.mindfulpace.app.data.backup.BackupManager
import com.mindfulpace.app.data.local.DailyLogEntity
import com.mindfulpace.app.data.local.HungerEntryEntity
import com.mindfulpace.app.data.local.MealEntity
import com.mindfulpace.app.data.local.MindfulPaceDatabase
import com.mindfulpace.app.data.local.WaterLogEntity
import com.mindfulpace.app.data.preferences.SettingsDataStore
import com.mindfulpace.app.domain.model.CompletedMeal
import com.mindfulpace.app.domain.model.DailySummary
import com.mindfulpace.app.domain.model.HungerEntry
import com.mindfulpace.app.domain.model.SevenDaySnapshot
import com.mindfulpace.app.domain.model.UserSettings
import com.mindfulpace.app.domain.model.WaterLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

class MindfulPaceRepository(
    private val database: MindfulPaceDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val backupManager: BackupManager
) {
    private val dailyLogDao = database.dailyLogDao()
    private val hungerDao = database.hungerDao()
    private val waterDao = database.waterDao()
    private val mealDao = database.mealDao()

    val settingsFlow: Flow<UserSettings> = settingsDataStore.settingsFlow
    val notificationBannerDismissedFlow: Flow<Boolean> =
        settingsDataStore.notificationBannerDismissedFlow

    suspend fun getSettings(): UserSettings = settingsDataStore.getSettings()

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        settingsDataStore.updateSettings(transform)
    }

    suspend fun setNotificationBannerDismissed(dismissed: Boolean) {
        settingsDataStore.setNotificationBannerDismissed(dismissed)
    }

    suspend fun getLastWaterNudgeEpochMs(): Long = settingsDataStore.getLastWaterNudgeEpochMs()

    suspend fun setLastWaterNudgeEpochMs(epochMs: Long) {
        settingsDataStore.setLastWaterNudgeEpochMs(epochMs)
    }

    fun observeDaySummary(date: LocalDate): Flow<DailySummary> {
        val dateKey = date.toString()
        return combine(
            dailyLogDao.observeByDate(dateKey),
            hungerDao.observeByDate(dateKey),
            waterDao.observeByDate(dateKey),
            mealDao.observeByDate(dateKey),
            settingsDataStore.settingsFlow
        ) { dailyLog, hungerEntities, waterEntities, mealEntities, settings ->
            val waterGoal = if (date == LocalDate.now()) {
                settings.dailyWaterGoalOz
            } else {
                dailyLog?.waterGoalOz ?: settings.dailyWaterGoalOz
            }
            val hungerMap = hungerEntities.associate { entity ->
                entity.hour to entity.toDomain()
            }
            val waterLogs = waterEntities.map { it.toDomain() }
            val meals = mealEntities.map { it.toDomain() }
            DailySummary(
                date = date,
                waterGoalOz = waterGoal,
                totalWaterOz = waterLogs.sumOf { it.amountOz },
                hungerByHour = hungerMap,
                waterLogs = waterLogs,
                meals = meals
            )
        }
    }

    fun observeHistorySummaries(): Flow<List<DailySummary>> {
        return combine(
            dailyLogDao.observeAll(),
            hungerDao.observeAll(),
            waterDao.observeAll(),
            mealDao.observeAll(),
            settingsDataStore.settingsFlow
        ) { dailyLogs, hungerEntities, waterEntities, mealEntities, settings ->
            val dailyLogMap = dailyLogs.associateBy { it.date }
            val hungerByDate = hungerEntities.groupBy { it.date }
            val waterByDate = waterEntities.groupBy { it.date }
            val mealsByDate = mealEntities.groupBy { it.date }

            val allDates = buildSet {
                addAll(dailyLogMap.keys)
                addAll(hungerByDate.keys)
                addAll(waterByDate.keys)
                addAll(mealsByDate.keys)
            }

            allDates
                .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
                .sortedDescending()
                .map { localDate ->
                    val key = localDate.toString()
                    val waterLogs = waterByDate[key].orEmpty().map { it.toDomain() }
                    val hungerMap = hungerByDate[key].orEmpty().associate { it.hour to it.toDomain() }
                    val meals = mealsByDate[key].orEmpty().map { it.toDomain() }
                    val goal = if (localDate == LocalDate.now()) {
                        settings.dailyWaterGoalOz
                    } else {
                        dailyLogMap[key]?.waterGoalOz ?: settings.dailyWaterGoalOz
                    }
                    DailySummary(
                        date = localDate,
                        waterGoalOz = goal,
                        totalWaterOz = waterLogs.sumOf { it.amountOz },
                        hungerByHour = hungerMap,
                        waterLogs = waterLogs,
                        meals = meals
                    )
                }
        }
    }

    fun computeSevenDaySnapshot(
        summaries: List<DailySummary>,
        today: LocalDate = LocalDate.now()
    ): SevenDaySnapshot {
        val cutoff = today.minusDays(6)
        val recentDays = summaries.filter { !it.date.isBefore(cutoff) && !it.date.isAfter(today) }
        val recentMeals = recentDays.flatMap { it.meals }

        val startRatings = recentMeals.mapNotNull { it.startHunger }
        val endRatings = recentMeals.mapNotNull { it.endHunger }
        val avgStart = if (startRatings.isNotEmpty()) startRatings.average().toFloat() else null
        val avgEnd = if (endRatings.isNotEmpty()) endRatings.average().toFloat() else null
        val pausesCompleted = recentMeals.count { it.pauseCompleted }

        val daysWithWater = recentDays.filter { it.totalWaterOz > 0 }
        val avgWater = if (daysWithWater.isNotEmpty()) {
            daysWithWater.map { it.totalWaterOz }.average().toInt()
        } else {
            0
        }

        return SevenDaySnapshot(
            averageStartHunger = avgStart,
            averageEndHunger = avgEnd,
            pausesCompleted = pausesCompleted,
            totalMeals = recentMeals.size,
            averageDailyWaterOz = avgWater,
            daysTracked = recentDays.size
        )
    }

    suspend fun logHunger(date: LocalDate, hour: Int, rating: Int) {
        val dateKey = date.toString()
        val now = System.currentTimeMillis()
        ensureDailyLog(dateKey, now)
        hungerDao.upsert(
            HungerEntryEntity(
                date = dateKey,
                hour = hour.coerceIn(0, 23),
                rating = rating.coerceIn(0, 5),
                loggedAtEpochMs = now
            )
        )
    }

    suspend fun clearHunger(date: LocalDate, hour: Int) {
        hungerDao.deleteByDateAndHour(date.toString(), hour.coerceIn(0, 23))
    }

    suspend fun hasHungerForHour(date: LocalDate, hour: Int): Boolean {
        return hungerDao.getForDateAndHour(date.toString(), hour) != null
    }

    suspend fun addWater(date: LocalDate, amountOz: Int) {
        if (amountOz <= 0) return
        val dateKey = date.toString()
        val now = System.currentTimeMillis()
        ensureDailyLog(dateKey, now)
        waterDao.insert(
            WaterLogEntity(
                date = dateKey,
                amountOz = amountOz,
                loggedAtEpochMs = now
            )
        )
    }

    suspend fun undoLastWater(date: LocalDate): Boolean {
        val latest = waterDao.getLatestForDate(date.toString()) ?: return false
        waterDao.deleteById(latest.id)
        return true
    }

    suspend fun getTotalWaterForDate(date: LocalDate): Int {
        return waterDao.getTotalOzForDate(date.toString())
    }

    suspend fun saveMeal(
        date: LocalDate,
        startedAtEpochMs: Long,
        endedAtEpochMs: Long,
        durationSeconds: Int,
        startHunger: Int?,
        endHunger: Int?,
        pauseCompleted: Boolean,
        finishedPhase3: Boolean,
        tags: List<String>
    ): Long {
        val dateKey = date.toString()
        ensureDailyLog(dateKey, endedAtEpochMs)
        return mealDao.insert(
            MealEntity(
                date = dateKey,
                startedAtEpochMs = startedAtEpochMs,
                endedAtEpochMs = endedAtEpochMs,
                durationSeconds = durationSeconds.coerceAtLeast(0),
                startHunger = startHunger?.coerceIn(0, 5),
                endHunger = endHunger?.coerceIn(0, 5),
                pauseCompleted = pauseCompleted,
                finishedPhase3 = finishedPhase3,
                tags = tags
            )
        )
    }

    suspend fun deleteMeal(mealId: Long) {
        mealDao.deleteById(mealId)
    }

    suspend fun exportBackupToUri(uri: Uri): Result<Unit> = backupManager.exportToUri(uri)

    suspend fun importBackupFromUri(uri: Uri): Result<BackupImportSummary> =
        backupManager.importFromUri(uri)

    private suspend fun ensureDailyLog(dateKey: String, nowEpochMs: Long) {
        val settings = settingsDataStore.getSettings()
        dailyLogDao.upsert(
            DailyLogEntity(
                date = dateKey,
                waterGoalOz = settings.dailyWaterGoalOz,
                updatedAtEpochMs = nowEpochMs
            )
        )
    }
}

private fun HungerEntryEntity.toDomain(): HungerEntry = HungerEntry(
    id = id,
    date = LocalDate.parse(date),
    hour = hour,
    rating = rating,
    loggedAtEpochMs = loggedAtEpochMs
)

private fun WaterLogEntity.toDomain(): WaterLog = WaterLog(
    id = id,
    date = LocalDate.parse(date),
    amountOz = amountOz,
    loggedAtEpochMs = loggedAtEpochMs
)

private fun MealEntity.toDomain(): CompletedMeal = CompletedMeal(
    id = id,
    date = LocalDate.parse(date),
    startedAtEpochMs = startedAtEpochMs,
    endedAtEpochMs = endedAtEpochMs,
    durationSeconds = durationSeconds,
    startHunger = startHunger,
    endHunger = endHunger,
    pauseCompleted = pauseCompleted,
    finishedPhase3 = finishedPhase3,
    tags = tags
)
