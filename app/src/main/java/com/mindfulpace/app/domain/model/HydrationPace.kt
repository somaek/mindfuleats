package com.mindfulpace.app.domain.model

import java.time.LocalTime

/**
 * Linear hydration pacing between 8:00 AM and 8:00 PM.
 * If actual intake is more than 8 oz behind the expected linear pace,
 * MindfulPace surfaces a calm clay-accented nudge.
 */
data class HydrationPaceStatus(
    val expectedOz: Int,
    val actualOz: Int,
    val deficitOz: Int,
    val isBehindPace: Boolean,
    val isWithinPacingWindow: Boolean
)

object HydrationPaceCalculator {
    const val PACE_START_HOUR = 8   // 8:00 AM
    const val PACE_END_HOUR = 20    // 8:00 PM
    const val BEHIND_THRESHOLD_OZ = 8f

    fun evaluate(
        actualOz: Int,
        dailyGoalOz: Int,
        now: LocalTime = LocalTime.now()
    ): HydrationPaceStatus {
        val startMinutes = PACE_START_HOUR * 60
        val endMinutes = PACE_END_HOUR * 60
        val nowMinutes = now.hour * 60 + now.minute

        val withinWindow = nowMinutes in startMinutes..endMinutes
        if (!withinWindow || dailyGoalOz <= 0) {
            return HydrationPaceStatus(
                expectedOz = if (nowMinutes > endMinutes) dailyGoalOz else 0,
                actualOz = actualOz,
                deficitOz = 0,
                isBehindPace = false,
                isWithinPacingWindow = false
            )
        }

        val totalWindowMinutes = (endMinutes - startMinutes).toFloat()
        val elapsedMinutes = (nowMinutes - startMinutes).toFloat()
        val fraction = (elapsedMinutes / totalWindowMinutes).coerceIn(0f, 1f)
        val expectedFloat = dailyGoalOz * fraction
        val deficitFloat = expectedFloat - actualOz
        val isBehind = deficitFloat > BEHIND_THRESHOLD_OZ

        return HydrationPaceStatus(
            expectedOz = expectedFloat.toInt(),
            actualOz = actualOz,
            deficitOz = deficitFloat.toInt().coerceAtLeast(0),
            isBehindPace = isBehind,
            isWithinPacingWindow = true
        )
    }
}
