package com.mindfulpace.app.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mindfulpace.app.MindfulPaceApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Handles the inline "+8 oz" notification action without opening the app:
 * logs 8 oz directly into Room for today's LocalDate and dismisses the notification.
 */
class HydrationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_LOG_8OZ) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val notificationManager = appContext.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = appContext as? MindfulPaceApplication
                app?.container?.repository?.addWater(LocalDate.now(), 8)
                notificationManager.cancel(NotificationChannels.NOTIFICATION_ID_HYDRATION)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_LOG_8OZ = "com.mindfulpace.app.notifications.LOG_8OZ"
    }
}
