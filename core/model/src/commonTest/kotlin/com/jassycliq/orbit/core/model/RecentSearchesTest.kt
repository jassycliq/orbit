package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class RecentSearchesTest {
    @Test
    fun newestFirstWithoutRepeats() {
        val list = listOf("kotlin", "compose")
        assertEquals(listOf("Compose", "kotlin"), RecentSearches.add(list, "  Compose "))
        assertEquals(listOf("rust", "kotlin", "compose"), RecentSearches.add(list, "rust"))
    }

    @Test
    fun blankLeavesTheListAlone() {
        assertEquals(listOf("a"), RecentSearches.add(listOf("a"), "   "))
    }

    @Test
    fun keepsAtMostTen() {
        val full = (1..RecentSearches.MAX).map { "q$it" }
        val added = RecentSearches.add(full, "new")
        assertEquals(RecentSearches.MAX, added.size)
        assertEquals("new", added.first())
        assertEquals("q9", added.last())
    }

    @Test
    fun removeIgnoresCase() {
        assertEquals(listOf("b"), RecentSearches.remove(listOf("A", "b"), "a"))
    }
}

class SearchNamesTest {
    @Test
    fun namesHaveNoSpaces() {
        kotlin.test.assertTrue(SearchNames.looksLikeName("AskReddit"))
        kotlin.test.assertTrue(SearchNames.looksLikeName("linux@lemmy.ml"))
        kotlin.test.assertTrue(SearchNames.looksLikeName("some_user-1"))
        kotlin.test.assertFalse(SearchNames.looksLikeName("best phone 2026"))
        kotlin.test.assertFalse(SearchNames.looksLikeName("a"))
        kotlin.test.assertFalse(SearchNames.looksLikeName("what?"))
    }
}
