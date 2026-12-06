package com.mindfulpace.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        DailyLogEntity::class,
        HungerEntryEntity::class,
        WaterLogEntity::class,
        MealEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class MindfulPaceDatabase : RoomDatabase() {
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun hungerDao(): HungerDao
    abstract fun waterDao(): WaterDao
    abstract fun mealDao(): MealDao

    companion object {
        private const val DATABASE_NAME = "mindful_pace.db"

        fun create(context: Context): MindfulPaceDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MindfulPaceDatabase::class.java,
                DATABASE_NAME
            ).build()
    }
}
