package com.jassycliq.orbit.core.designsystem.components

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class MetaLineTest {
    // community, author (may be cut to 60), age, percent
    private val widths = intArrayOf(160, 140, 20, 30)
    private val minimums = intArrayOf(160, 60, 20, 30)
    private val gaps = IntArray(4) { 10 }

    private fun fit(maxWidth: Int) = fitMetaLines(widths, minimums, gaps, maxWidth)

    @Test
    fun everythingFitsOnOneLine() {
        val fitted = fit(380)
        assertEquals(listOf(0..3), fitted.lines)
        assertContentEquals(widths, fitted.widths)
    }

    @Test
    fun aNameIsCutWhenThatKeepsOneLine() {
        val fitted = fit(320)
        assertEquals(listOf(0..3), fitted.lines)
        assertContentEquals(intArrayOf(160, 80, 20, 30), fitted.widths)
    }

    @Test
    fun wholeItemsMoveToTheNextLineAtFullWidth() {
        val fitted = fit(220)
        assertEquals(listOf(0..0, 1..3), fitted.lines)
        assertContentEquals(widths, fitted.widths)
    }

    @Test
    fun anItemWiderThanTheLineIsCutToIt() {
        val fitted = fit(150)
        assertEquals(0..0, fitted.lines.first())
        assertEquals(150, fitted.widths[0])
    }

    @Test
    fun noLineIsWiderThanTheRoom() {
        for (maxWidth in 40..400) {
            val fitted = fit(maxWidth)
            assertEquals((0..3).toList(), fitted.lines.flatten())
            fitted.lines.forEach { line ->
                val used = line.sumOf { fitted.widths[it] } + gaps[0] * (line.count() - 1)
                assertEquals(true, used <= maxWidth, "$line takes $used of $maxWidth")
            }
        }
    }

    @Test
    fun nothingToShow() = assertEquals(emptyList(), fitMetaLines(IntArray(0), IntArray(0), IntArray(0), 100).lines)
}
