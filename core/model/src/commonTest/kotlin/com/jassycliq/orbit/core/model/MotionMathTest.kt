package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MotionMathTest {
    @Test
    fun rubberBandStartsAtTheResistanceAndNeverReachesTheMax() {
        val small = rubberBand(1f, maxTravel = 24f, resistance = 0.2f)
        assertTrue(small in 0.19f..0.2f, "a small pull moves at about the resistance: $small")
        val huge = rubberBand(10_000f, maxTravel = 24f, resistance = 0.2f)
        assertTrue(huge < 24f && huge > 23f, "a huge pull approaches but never passes the max: $huge")
    }

    @Test
    fun rubberBandKeepsTheDirection() {
        assertEquals(-rubberBand(50f, 24f), rubberBand(-50f, 24f))
        assertEquals(0f, rubberBand(0f, 24f))
    }

    @Test
    fun rubberBandGrowsMonotonically() {
        val values = (0..200 step 10).map { rubberBand(it.toFloat(), 24f) }
        assertEquals(values.sorted(), values)
    }

    @Test
    fun zoomInsideTheLimitsFollowsTheFingers() {
        val limits = ZoomLimits()
        assertEquals(2.5f, limits.resist(2.5f))
        assertNull(limits.settle(2.5f))
    }

    @Test
    fun zoomPastTheLimitsMeetsFrictionAndSpringsBack() {
        val limits = ZoomLimits(min = 1f, max = 5f, underTravel = 0.2f, overTravel = 0.5f)
        val under = limits.resist(0.1f)
        assertTrue(under < 1f && under > 0.8f, "pinching in stays above the floor: $under")
        val over = limits.resist(50f)
        assertTrue(over > 5f && over < 5.5f, "pinching out stays below the ceiling: $over")
        assertEquals(1f, limits.settle(under))
        assertEquals(5f, limits.settle(over))
    }

    @Test
    fun shortJumpsAnimateAllTheWay() {
        assertNull(jumpSnapIndex(current = 10, target = 14))
        assertNull(jumpSnapIndex(current = 10, target = 5))
    }

    @Test
    fun longJumpsSnapCloseThenAnimateTheLastRows() {
        assertEquals(98, jumpSnapIndex(current = 0, target = 100))
        assertEquals(2, jumpSnapIndex(current = 100, target = 0))
        assertEquals(42, jumpSnapIndex(current = 80, target = 40))
    }
}
