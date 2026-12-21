package com.jassycliq.orbit.core.keyboard

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ListCursorTest {
    @Test
    fun firstStepPicksTheFirstRowOnScreen() {
        assertEquals(4, ListCursor.step(current = null, rows = 1..20, visible = 4..9, forward = true))
    }

    @Test
    fun firstStepBackPicksTheLastRowOnScreen() {
        assertEquals(9, ListCursor.step(current = null, rows = 1..20, visible = 4..9, forward = false))
    }

    @Test
    fun skipsHeaderRowsOnScreen() {
        assertEquals(1, ListCursor.step(current = null, rows = 1..20, visible = 0..5, forward = true))
    }

    @Test
    fun stepsAndStopsAtTheEnds() {
        assertEquals(6, ListCursor.step(current = 5, rows = 1..20, visible = 4..9, forward = true))
        assertEquals(4, ListCursor.step(current = 5, rows = 1..20, visible = 4..9, forward = false))
        assertEquals(20, ListCursor.step(current = 20, rows = 1..20, visible = 15..20, forward = true))
        assertEquals(1, ListCursor.step(current = 1, rows = 1..20, visible = 0..5, forward = false))
    }

    @Test
    fun aCursorScrolledAwayRestartsFromTheScreen() {
        assertEquals(30, ListCursor.step(current = 5, rows = 1..60, visible = 30..36, forward = true))
    }

    @Test
    fun emptyListHasNoCursor() {
        assertNull(ListCursor.step(current = null, rows = IntRange.EMPTY, visible = 0..3, forward = true))
    }

    @Test
    fun onlyHeaderOnScreenStartsAtFirstRow() {
        assertEquals(1, ListCursor.step(current = null, rows = 1..3, visible = 0..0, forward = true))
    }

    @Test
    fun keepDropsACursorOffScreen() {
        assertEquals(5, ListCursor.keep(5, 3..8))
        assertNull(ListCursor.keep(1, 3..8))
    }
}
