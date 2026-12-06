package com.mindfulpace.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mindfulpace.app.MindfulPaceApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Reschedules top-of-hour hunger and hydration reminders after device reboot or app update.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = appContext as? MindfulPaceApplication ?: return@launch
                val settings = app.container.repository.getSettings()
                ReminderScheduler.scheduleNext(appContext, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
