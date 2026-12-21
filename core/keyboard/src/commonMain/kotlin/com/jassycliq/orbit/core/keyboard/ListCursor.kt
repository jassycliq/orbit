package com.jassycliq.orbit.core.keyboard

/**
 * Where a list's keyboard cursor goes next. The cursor only steps from a row that's on screen: once the list
 * has been scrolled away from it (by touch, a wheel or a page key) the next step starts from what's showing.
 */
object ListCursor {
    /**
     * The row after (or before, when not [forward]) [current], within [rows]. [visible] are the rows on screen;
     * with no cursor, or one scrolled out of view, the first row on screen in [rows] is picked (the last one when
     * moving back). Null when [rows] is empty.
     */
    fun step(current: Int?, rows: IntRange, visible: IntRange, forward: Boolean): Int? {
        if (rows.isEmpty()) return null
        if (current == null || current !in rows || current !in visible) return startRow(rows, visible, forward)
        return (if (forward) current + 1 else current - 1).coerceIn(rows)
    }

    /** The cursor to keep after the list scrolled: null once it's off screen. */
    fun keep(current: Int?, visible: IntRange): Int? = current?.takeIf { it in visible }

    private fun startRow(rows: IntRange, visible: IntRange, forward: Boolean): Int {
        val first = maxOf(rows.first, visible.first)
        val last = minOf(rows.last, visible.last)
        return when {
            first > last -> if (visible.last < rows.first) rows.first else rows.last
            forward -> first
            else -> last
        }
    }
}
