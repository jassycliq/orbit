package com.jassycliq.orbit.core.designsystem.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ScrubBarMathTest {
    @Test
    fun aFingerOnThePlayheadKeepsItsDistance() {
        assertEquals(10f, grabOffset(x = 90f, playhead = 100f, reach = 24f))
        assertEquals(-24f, grabOffset(x = 124f, playhead = 100f, reach = 24f))
    }

    @Test
    fun aFingerElsewhereTakesThePlayheadToIt() = assertEquals(0f, grabOffset(x = 200f, playhead = 100f, reach = 24f))

    @Test
    fun positionsStayInsideTheVideo() {
        assertEquals(0.5f, scrubFraction(x = 100f, width = 200f))
        assertEquals(0f, scrubFraction(x = -20f, width = 200f))
        assertEquals(1f, scrubFraction(x = 260f, width = 200f))
        assertEquals(0f, scrubFraction(x = 10f, width = 0f))
    }
}
