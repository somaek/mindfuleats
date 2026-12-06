package com.mindfulpace.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object NotificationChannels {
    const val TIMER_CHANNEL_ID = "mindful_meal_timer"
    const val HUNGER_CHANNEL_ID = "hourly_hunger_checkin"
    const val HYDRATION_CHANNEL_ID = "hydration_pace_nudge"

    const val NOTIFICATION_ID_HUNGER = 2001
    const val NOTIFICATION_ID_HYDRATION = 2002

    fun createAll(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val timerChannel = NotificationChannel(
            TIMER_CHANNEL_ID,
            "10-5-10 Meal Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Quiet ongoing countdown during your mindful meal."
            setShowBadge(false)
        }

        val hungerChannel = NotificationChannel(
            HUNGER_CHANNEL_ID,
            "Hourly Hunger Check-Ins",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle top-of-the-hour prompts to notice your hunger level."
            setShowBadge(false)
        }

        val hydrationChannel = NotificationChannel(
            HYDRATION_CHANNEL_ID,
            "Hydration Pace Nudges",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Calm reminders when your water intake falls behind pace."
            setShowBadge(false)
        }

        manager.createNotificationChannels(
            listOf(timerChannel, hungerChannel, hydrationChannel)
        )
    }

    fun hasPostPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
