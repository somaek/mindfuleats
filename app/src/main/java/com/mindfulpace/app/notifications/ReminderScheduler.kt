package com.mindfulpace.app.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.mindfulpace.app.domain.model.HydrationPaceCalculator
import com.mindfulpace.app.domain.model.UserSettings
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Schedules a lightweight chained OneTimeWorkRequest aligned to the top of the next
 * active hour so hunger check-ins (configured window) and hydration pace nudges (8 AM – 8 PM)
 * stay timely without drifting.
 */
object ReminderScheduler {
    private const val UNIQUE_WORK_NAME = "mindful_pace_hourly_checkin"

    fun scheduleNext(context: Context, settings: UserSettings) {
        val workManager = WorkManager.getInstance(context.applicationContext)

        if (!settings.hourlyHungerNotifications && !settings.hydrationPaceNotifications) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val delayMillis = computeDelayToNextActiveHourMillis(
            now = ZonedDateTime.now(),
            settings = settings
        )

        val request = OneTimeWorkRequestBuilder<HourlyCheckInWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(UNIQUE_WORK_NAME)
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun computeDelayToNextActiveHourMillis(
        now: ZonedDateTime,
        settings: UserSettings
    ): Long {
        val activeHours = buildSet {
            if (settings.hourlyHungerNotifications) {
                addAll(settings.checkInHours)
            }
            if (settings.hydrationPaceNotifications) {
                addAll(HydrationPaceCalculator.PACE_START_HOUR..HydrationPaceCalculator.PACE_END_HOUR)
            }
        }.sorted()

        if (activeHours.isEmpty()) return TimeUnit.HOURS.toMillis(1)

        // Start checking from the top of the next hour
        var candidate = now.truncatedTo(java.time.temporal.ChronoUnit.HOURS).plusHours(1)

        // Find the earliest top-of-hour in activeHours (today or tomorrow)
        val nextTarget = run {
            val todayMatch = activeHours.firstOrNull { it >= candidate.hour }
            if (todayMatch != null && candidate.toLocalDate() == now.toLocalDate()) {
                candidate.withHour(todayMatch)
            } else {
                now.toLocalDate()
                    .plusDays(1)
                    .atTime(activeHours.first(), 0)
                    .atZone(now.zone)
            }
        }

        return Duration.between(now, nextTarget).toMillis().coerceAtLeast(30_000L)
    }
}
