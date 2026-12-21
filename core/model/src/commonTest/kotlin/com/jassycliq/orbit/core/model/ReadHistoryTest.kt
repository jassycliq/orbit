package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReadHistoryTest {
    @Test
    fun appendKeepsNewestLastWithoutDuplicates() {
        val ids = ReadHistory.append(ReadHistory.append(ReadHistory.append(emptyList(), "a"), "b"), "a")
        assertEquals(listOf("b", "a"), ids)
    }

    @Test
    fun appendCapsAtMax() {
        assertEquals(listOf("b", "c", "d"), ReadHistory.append(listOf("a", "b", "c"), "d", max = 3))
    }

    @Test
    fun appendIgnoresBlank() {
        assertEquals(listOf("a"), ReadHistory.append(listOf("a"), " "))
    }

    @Test
    fun pagesNewestFirst() {
        val ids = listOf("a", "b", "c", "d", "e")
        val (first, cursor) = ReadHistory.page(ids, after = null, size = 2)
        assertEquals(listOf("e", "d"), first)
        assertEquals("2", cursor)
        val (second, next) = ReadHistory.page(ids, cursor, size = 2)
        assertEquals(listOf("c", "b"), second)
        val (last, end) = ReadHistory.page(ids, next, size = 2)
        assertEquals(listOf("a"), last)
        assertNull(end)
    }
}
