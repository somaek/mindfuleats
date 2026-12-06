package com.mindfulpace.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class HydrationPaceCalculatorTest {

    @Test
    fun `before 8am is outside pacing window and not behind pace`() {
        val status = HydrationPaceCalculator.evaluate(
            actualOz = 0,
            dailyGoalOz = 64,
            now = LocalTime.of(7, 30)
        )
        assertFalse(status.isWithinPacingWindow)
        assertFalse(status.isBehindPace)
    }

    @Test
    fun `at 2pm halfway through 8am-8pm expected is 32 oz and 20 oz triggers nudge`() {
        val status = HydrationPaceCalculator.evaluate(
            actualOz = 20,
            dailyGoalOz = 64,
            now = LocalTime.of(14, 0)
        )
        assertTrue(status.isWithinPacingWindow)
        assertEquals(32, status.expectedOz)
        assertEquals(12, status.deficitOz)
        assertTrue(status.isBehindPace)
    }

    @Test
    fun `exactly 8 oz behind does not trigger nudge since threshold is strictly more than 8 oz`() {
        val status = HydrationPaceCalculator.evaluate(
            actualOz = 24,
            dailyGoalOz = 64,
            now = LocalTime.of(14, 0)
        )
        assertTrue(status.isWithinPacingWindow)
        assertEquals(32, status.expectedOz)
        assertFalse(status.isBehindPace)
    }

    @Test
    fun `after 8pm is outside pacing window`() {
        val status = HydrationPaceCalculator.evaluate(
            actualOz = 16,
            dailyGoalOz = 64,
            now = LocalTime.of(20, 30)
        )
        assertFalse(status.isWithinPacingWindow)
        assertFalse(status.isBehindPace)
    }
}
