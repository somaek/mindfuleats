package com.mindfulpace.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyLogDao {
    @Query("SELECT * FROM daily_logs WHERE date = :date LIMIT 1")
    fun observeByDate(date: String): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs ORDER BY date DESC")
    fun observeAll(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY date DESC")
    suspend fun getAll(): List<DailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<DailyLogEntity>)

    @Query("DELETE FROM daily_logs")
    suspend fun deleteAll()
}

@Dao
interface HungerDao {
    @Query("SELECT * FROM hunger_entries WHERE date = :date ORDER BY hour ASC")
    fun observeByDate(date: String): Flow<List<HungerEntryEntity>>

    @Query("SELECT * FROM hunger_entries ORDER BY date DESC, hour ASC")
    fun observeAll(): Flow<List<HungerEntryEntity>>

    @Query("SELECT * FROM hunger_entries ORDER BY date DESC, hour ASC")
    suspend fun getAll(): List<HungerEntryEntity>

    @Query("SELECT * FROM hunger_entries WHERE date = :date AND hour = :hour LIMIT 1")
    suspend fun getForDateAndHour(date: String, hour: Int): HungerEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: HungerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<HungerEntryEntity>)

    @Query("DELETE FROM hunger_entries WHERE date = :date AND hour = :hour")
    suspend fun deleteByDateAndHour(date: String, hour: Int)

    @Query("DELETE FROM hunger_entries")
    suspend fun deleteAll()
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_logs WHERE date = :date ORDER BY loggedAtEpochMs DESC")
    fun observeByDate(date: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY date DESC, loggedAtEpochMs DESC")
    fun observeAll(): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs ORDER BY date DESC, loggedAtEpochMs DESC")
    suspend fun getAll(): List<WaterLogEntity>

    @Query("SELECT COALESCE(SUM(amountOz), 0) FROM water_logs WHERE date = :date")
    suspend fun getTotalOzForDate(date: String): Int

    @Query("SELECT * FROM water_logs WHERE date = :date ORDER BY loggedAtEpochMs DESC, id DESC LIMIT 1")
    suspend fun getLatestForDate(date: String): WaterLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: WaterLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<WaterLogEntity>)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM water_logs")
    suspend fun deleteAll()
}

@Dao
interface MealDao {
    @Query("SELECT * FROM meals WHERE date = :date ORDER BY endedAtEpochMs DESC")
    fun observeByDate(date: String): Flow<List<MealEntity>>

    @Query("SELECT * FROM meals ORDER BY date DESC, endedAtEpochMs DESC")
    fun observeAll(): Flow<List<MealEntity>>

    @Query("SELECT * FROM meals ORDER BY date DESC, endedAtEpochMs DESC")
    suspend fun getAll(): List<MealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: MealEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(meals: List<MealEntity>)

    @Query("DELETE FROM meals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM meals")
    suspend fun deleteAll()
}
