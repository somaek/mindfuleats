package com.mindfulpace.app.domain.model

import java.time.LocalDate

data class HungerEntry(
    val id: Long,
    val date: LocalDate,
    val hour: Int,
    val rating: Int,
    val loggedAtEpochMs: Long
)

data class WaterLog(
    val id: Long,
    val date: LocalDate,
    val amountOz: Int,
    val loggedAtEpochMs: Long
)

data class CompletedMeal(
    val id: Long,
    val date: LocalDate,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val durationSeconds: Int,
    val startHunger: Int?,
    val endHunger: Int?,
    val pauseCompleted: Boolean,
    val finishedPhase3: Boolean,
    val tags: List<String>
)

data class DailySummary(
    val date: LocalDate,
    val waterGoalOz: Int,
    val totalWaterOz: Int,
    val hungerByHour: Map<Int, HungerEntry>,
    val waterLogs: List<WaterLog>,
    val meals: List<CompletedMeal>
)

data class SevenDaySnapshot(
    val averageStartHunger: Float?,
    val averageEndHunger: Float?,
    val pausesCompleted: Int,
    val totalMeals: Int,
    val averageDailyWaterOz: Int,
    val daysTracked: Int
)

fun formatHourShort(hour: Int): String {
    val normalized = ((hour % 24) + 24) % 24
    return when {
        normalized == 0 -> "12a"
        normalized < 12 -> "${normalized}a"
        normalized == 12 -> "12p"
        else -> "${normalized - 12}p"
    }
}

fun formatHourLong(hour: Int): String {
    val normalized = ((hour % 24) + 24) % 24
    return when {
        normalized == 0 -> "12:00 AM"
        normalized < 12 -> "$normalized:00 AM"
        normalized == 12 -> "12:00 PM"
        else -> "${normalized - 12}:00 PM"
    }
}
