package com.tronx.liveupdatelab

import com.tronx.liveupdatelab.model.AnimateMath
import com.tronx.liveupdatelab.model.MetricSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class AnimateMathTest {
    @Test
    fun progressClampsAndWraps() {
        assertEquals(60, AnimateMath.nextProgress(50, 10))
        assertEquals(100, AnimateMath.nextProgress(95, 5))
        assertEquals(100, AnimateMath.nextProgress(100, 0))
        assertEquals(0, AnimateMath.nextProgress(100, 10))
        assertEquals(0, AnimateMath.nextProgress(90, 20))
        assertEquals(0, AnimateMath.nextProgress(0, -5))
        assertEquals(40, AnimateMath.nextProgress(50, -10))
        assertEquals(100, AnimateMath.nextProgress(150, 0))
        assertEquals(0, AnimateMath.nextProgress(150, 10))
        assertEquals(0, AnimateMath.nextProgress(-20, 0))
        assertEquals(10, AnimateMath.nextProgress(-20, 10))
    }

    @Test
    fun metricValuesClimb() {
        assertEquals("4.3", AnimateMath.stepValue("4.2"))
        assertEquals("5.0", AnimateMath.stepValue("4.9"))
        assertEquals("10.0", AnimateMath.stepValue("9.9"))
        assertEquals("5:41", AnimateMath.stepValue("5:40"))
        assertEquals("6:00", AnimateMath.stepValue("5:59"))
        assertEquals("143", AnimateMath.stepValue("142"))
        assertEquals("1", AnimateMath.stepValue(""))
        assertEquals("Ready ·", AnimateMath.stepValue("Ready"))
    }

    @Test
    fun criticalReadingStaysWhileOthersClimb() {
        val next = AnimateMath.stepMetrics(
            listOf(
                MetricSpec(label = "Heart", value = "142", unit = "bpm", critical = true),
                MetricSpec(label = "Pace", value = "5:40", unit = "/km"),
                MetricSpec(label = "Dist", value = "4.2", unit = "km"),
            ),
        )
        assertEquals("142", next[0].value)
        assertEquals("5:41", next[1].value)
        assertEquals("4.3", next[2].value)
        assertEquals(listOf("bpm", "/km", "km"), next.map { it.unit })
    }

    @Test
    fun onlyReadingStillClimbs() {
        val next = AnimateMath.stepMetrics(
            listOf(MetricSpec(label = "Heart", value = "62", critical = true)),
        )
        assertEquals("63", next.single().value)
    }
}
