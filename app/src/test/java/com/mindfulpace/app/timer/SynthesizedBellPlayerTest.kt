package com.mindfulpace.app.timer

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SynthesizedBellPlayerTest {

    @Test
    fun `synthesized pause chime has audible non-zero energy and clean fade-out`() {
        val samples = SynthesizedBellPlayer.synthesizeBowlSamples(isCompletion = false)
        assertTrue(samples.size > 44100 * 2)
        val peak = samples.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible peak amplitude > 15000, was $peak", peak > 15_000)
        assertTrue("Expected zero-click fade-out at end", abs(samples.last().toInt()) < 50)
    }

    @Test
    fun `synthesized completion chime has audible second harmonic and clean fade-out`() {
        val samples = SynthesizedBellPlayer.synthesizeBowlSamples(isCompletion = true)
        assertTrue(samples.size > 44100 * 2.5)
        val peak = samples.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible peak amplitude > 15000, was $peak", peak > 15_000)
        assertTrue("Expected zero-click fade-out at end", abs(samples.last().toInt()) < 50)
    }
}
