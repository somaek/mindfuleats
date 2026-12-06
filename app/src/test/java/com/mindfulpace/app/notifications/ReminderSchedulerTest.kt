package com.mindfulpace.app.notifications

import com.mindfulpace.app.domain.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class ReminderSchedulerTest {

    @Test
    fun `schedules next top of hour within window`() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(2026, 5, 10, 10, 15, 0, 0, zone)
        val settings = UserSettings(
            checkInStartHour = 8,
            checkInEndHour = 18,
            hourlyHungerNotifications = true,
            hydrationPaceNotifications = true
        )
        val delayMs = ReminderScheduler.computeDelayToNextActiveHourMillis(now, settings)
        assertEquals(TimeUnit.MINUTES.toMillis(45), delayMs)
    }

    @Test
    fun `rolls over to 8am next morning when past window`() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(2026, 5, 10, 21, 0, 0, 0, zone)
        val settings = UserSettings(
            checkInStartHour = 8,
            checkInEndHour = 18,
            hourlyHungerNotifications = true,
            hydrationPaceNotifications = true
        )
        val delayMs = ReminderScheduler.computeDelayToNextActiveHourMillis(now, settings)
        assertEquals(TimeUnit.HOURS.toMillis(11), delayMs)
    }
}
