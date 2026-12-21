package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatTest {
    @Test
    fun compactCounts() {
        assertEquals("950", compactCount(950))
        assertEquals("1.2k", compactCount(1_234))
        assertEquals("25k", compactCount(25_000))
        assertEquals("1.2m", compactCount(1_200_000))
        assertEquals("-1.5k", compactCount(-1_500))
    }

    @Test
    fun relativeAges() {
        assertEquals("now", relativeAge(100, 130))
        assertEquals("5m", relativeAge(0, 300))
        assertEquals("3h", relativeAge(0, 3 * 3_600))
        assertEquals("2d", relativeAge(0, 2 * 86_400))
    }

    @Test
    fun voteToggle() {
        assertEquals(VoteDirection.None, VoteDirection.Up.toggled(VoteDirection.Up))
        assertEquals(VoteDirection.Down, VoteDirection.Up.toggled(VoteDirection.Down))
        assertEquals(-2, VoteDirection.Up.scoreDeltaTo(VoteDirection.Down))
    }
}
