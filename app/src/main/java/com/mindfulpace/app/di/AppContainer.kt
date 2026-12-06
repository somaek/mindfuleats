package com.mindfulpace.app.di

import android.content.Context
import com.mindfulpace.app.data.backup.BackupManager
import com.mindfulpace.app.data.local.MindfulPaceDatabase
import com.mindfulpace.app.data.preferences.SettingsDataStore
import com.mindfulpace.app.data.repository.MindfulPaceRepository
import com.mindfulpace.app.timer.MealTimerController

/**
 * Lightweight manual dependency injection container — zero Hilt/Dagger boilerplate.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: MindfulPaceDatabase by lazy {
        MindfulPaceDatabase.create(appContext)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val backupManager: BackupManager by lazy {
        BackupManager(
            context = appContext,
            database = database,
            settingsDataStore = settingsDataStore
        )
    }

    val repository: MindfulPaceRepository by lazy {
        MindfulPaceRepository(
            database = database,
            settingsDataStore = settingsDataStore,
            backupManager = backupManager
        )
    }

    val mealTimerController: MealTimerController by lazy {
        MealTimerController(appContext)
    }
}
