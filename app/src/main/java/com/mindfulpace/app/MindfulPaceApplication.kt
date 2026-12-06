package com.mindfulpace.app

import android.app.Application
import com.mindfulpace.app.di.AppContainer
import com.mindfulpace.app.notifications.NotificationChannels
import com.mindfulpace.app.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MindfulPaceApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.createAll(this)

        appScope.launch {
            val settings = container.repository.getSettings()
            ReminderScheduler.scheduleNext(this@MindfulPaceApplication, settings)
        }
    }
}
