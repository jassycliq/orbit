package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FeedSortChoiceTest {
    @Test
    fun encodesAndDecodesWithTimeRange() {
        val top = FeedSortChoice(FeedSort.Top, TimeRange.Week)
        assertEquals("Top:Week", top.encode())
        assertEquals(top, FeedSortChoice.decode(top.encode()))
        assertEquals(FeedSortChoice(FeedSort.Hot), FeedSortChoice.decode("Hot"))
    }

    @Test
    fun decodeDropsUnknownValuesAndStrayTimeRanges() {
        assertNull(FeedSortChoice.decode(null))
        assertNull(FeedSortChoice.decode("Sideways"))
        assertEquals(FeedSortChoice(FeedSort.New), FeedSortChoice.decode("New:Week"))
        assertEquals(FeedSortChoice(FeedSort.Top), FeedSortChoice.decode("Top:Never"))
    }

    @Test
    fun rememberedSortWinsThenDefaultThenTheSourcesFirst() {
        val all = FeedSort.entries
        val remembered = FeedSortChoice(FeedSort.New)
        val default = FeedSortChoice(FeedSort.Top, TimeRange.Day)
        assertEquals(remembered, FeedSortChoice.initial(remembered, default, all))
        assertEquals(default, FeedSortChoice.initial(null, default, all))
        // A source without the remembered or default sort falls back to what it offers.
        assertEquals(default, FeedSortChoice.initial(remembered, default, all - FeedSort.New))
        assertEquals(FeedSortChoice(FeedSort.Hot), FeedSortChoice.initial(remembered, default, listOf(FeedSort.Hot, FeedSort.Best)))
    }
}
