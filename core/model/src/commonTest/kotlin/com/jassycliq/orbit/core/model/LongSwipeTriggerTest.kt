package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LongSwipeTriggerTest {
    @Test
    fun phoneRowUsesHalfTheWidthAtNormal() {
        assertEquals(200f, LongSwipeTrigger.Normal.distanceDp(rowWidthDp = 400f, shortDp = 72f))
    }

    @Test
    fun tabletRowIsCapped() {
        assertEquals(220f, LongSwipeTrigger.Normal.distanceDp(rowWidthDp = 840f, shortDp = 72f))
        assertEquals(160f, LongSwipeTrigger.Short.distanceDp(rowWidthDp = 840f, shortDp = 72f))
        assertEquals(300f, LongSwipeTrigger.Far.distanceDp(rowWidthDp = 840f, shortDp = 72f))
    }

    @Test
    fun narrowRowStillLeavesRoomAfterTheShortSwipe() {
        assertEquals(144f, LongSwipeTrigger.Short.distanceDp(rowWidthDp = 200f, shortDp = 72f))
    }

    @Test
    fun triggersAreOrderedAtEveryWidth() {
        listOf(240f, 360f, 411f, 600f, 840f, 1200f).forEach { width ->
            val (s, n, f) = LongSwipeTrigger.entries.map { it.distanceDp(width, 72f) }
            assertTrue(s <= n && n <= f, "width $width: $s, $n, $f")
        }
    }
}
