package com.mindfulpace.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mindfulpace.app.MainActivity
import com.mindfulpace.app.MindfulPaceApplication
import com.mindfulpace.app.R
import com.mindfulpace.app.domain.model.HydrationPaceCalculator
import com.mindfulpace.app.domain.model.formatHourLong
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class HourlyCheckInWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MindfulPaceApplication ?: return Result.success()
        val repository = app.container.repository
        val settings = repository.getSettings()

        try {
            if (NotificationChannels.hasPostPermission(applicationContext)) {
                val today = LocalDate.now()
                val nowTime = LocalTime.now()
                val currentHour = nowTime.hour
                val notificationManager = applicationContext.getSystemService(
                    Context.NOTIFICATION_SERVICE
                ) as NotificationManager

                // 1. Hourly Hunger Check-In (only if in window and not yet logged in Room)
                if (settings.hourlyHungerNotifications &&
                    currentHour in settings.checkInStartHour..settings.checkInEndHour
                ) {
                    val alreadyLogged = repository.hasHungerForHour(today, currentHour)
                    if (!alreadyLogged) {
                        postHungerCheckInNotification(notificationManager, currentHour)
                    }
                }

                // 2. Hydration Pace Nudge (8 AM – 8 PM, >8 oz behind, max once every 2 hours)
                if (settings.hydrationPaceNotifications) {
                    val actualOz = repository.getTotalWaterForDate(today)
                    val paceStatus = HydrationPaceCalculator.evaluate(
                        actualOz = actualOz,
                        dailyGoalOz = settings.dailyWaterGoalOz,
                        now = nowTime
                    )
                    val nowEpochMs = System.currentTimeMillis()
                    val lastNudgeMs = repository.getLastWaterNudgeEpochMs()
                    val twoHoursMs = TimeUnit.HOURS.toMillis(2)

                    if (paceStatus.isWithinPacingWindow &&
                        paceStatus.isBehindPace &&
                        (nowEpochMs - lastNudgeMs) >= twoHoursMs
                    ) {
                        repository.setLastWaterNudgeEpochMs(nowEpochMs)
                        postHydrationNudgeNotification(
                            manager = notificationManager,
                            actualOz = actualOz,
                            goalOz = settings.dailyWaterGoalOz
                        )
                    }
                }
            }
        } finally {
            // Chain next top-of-hour check-in
            ReminderScheduler.scheduleNext(applicationContext, settings)
        }

        return Result.success()
    }

    private fun postHungerCheckInNotification(
        manager: NotificationManager,
        hour: Int
    ) {
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_TODAY)
            putExtra(MainActivity.EXTRA_OPEN_HUNGER_HOUR, hour)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            REQ_HUNGER_TAP + hour,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            NotificationChannels.HUNGER_CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_notification_zen)
            .setContentTitle("Gentle hunger check-in")
            .setContentText("How does your appetite feel at ${formatHourLong(hour)}?")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(NotificationChannels.NOTIFICATION_ID_HUNGER, notification)
    }

    private fun postHydrationNudgeNotification(
        manager: NotificationManager,
        actualOz: Int,
        goalOz: Int
    ) {
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_TODAY)
        }
        val openPendingIntent = PendingIntent.getActivity(
            applicationContext,
            REQ_HYDRATION_TAP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val logWaterIntent = Intent(applicationContext, HydrationActionReceiver::class.java).apply {
            action = HydrationActionReceiver.ACTION_LOG_8OZ
        }
        val logWaterPendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            REQ_HYDRATION_LOG_8OZ,
            logWaterIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            applicationContext,
            NotificationChannels.HYDRATION_CHANNEL_ID
        )
            .setSmallIcon(R.drawable.ic_notification_zen)
            .setContentTitle("Pause for a slow glass of water")
            .setContentText("You're at $actualOz of $goalOz oz today. Take a calm sip when ready.")
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .addAction(0, "+8 oz", logWaterPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(NotificationChannels.NOTIFICATION_ID_HYDRATION, notification)
    }

    companion object {
        private const val REQ_HUNGER_TAP = 3100
        private const val REQ_HYDRATION_TAP = 3200
        private const val REQ_HYDRATION_LOG_8OZ = 3201
    }
}
