package com.mindfulpace.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Partitioned strictly by local calendar date (ISO-8601 "YYYY-MM-DD", midnight to midnight).
 */
@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey
    val date: String,
    val waterGoalOz: Int,
    val note: String = "",
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "hunger_entries",
    indices = [
        Index(value = ["date"]),
        Index(value = ["date", "hour"], unique = true)
    ]
)
data class HungerEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String,
    val hour: Int,
    val rating: Int,
    val loggedAtEpochMs: Long
)

@Entity(
    tableName = "water_logs",
    indices = [Index(value = ["date"])]
)
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String,
    val amountOz: Int,
    val loggedAtEpochMs: Long
)

@Entity(
    tableName = "meals",
    indices = [Index(value = ["date"])]
)
data class MealEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val durationSeconds: Int,
    val startHunger: Int?,
    val endHunger: Int?,
    val pauseCompleted: Boolean,
    val finishedPhase3: Boolean,
    val tags: List<String>
)
