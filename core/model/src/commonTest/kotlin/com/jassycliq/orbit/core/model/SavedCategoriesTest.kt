package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SavedCategoriesTest {
    @Test
    fun normalizeTrimsAndCollapses() {
        assertEquals("Recipes to try", SavedCategories.normalize("  Recipes   to\ttry "))
        assertNull(SavedCategories.normalize("   "))
    }

    @Test
    fun sortedIsCaseInsensitiveAndDistinct() {
        assertEquals(listOf("apple", "Banana", "cherry"), SavedCategories.sorted(listOf("cherry", "Banana", "apple", "Apple")))
    }

    @Test
    fun filterByCategory() {
        val items = listOf("t3_a", "t1_b", "t3_c")
        val assignments = mapOf("t3_a" to "Funny", "t3_c" to "Recipes")
        assertEquals(items, SavedCategories.filter(items, assignments, null) { it })
        assertEquals(listOf("t3_a"), SavedCategories.filter(items, assignments, "funny") { it })
    }
}
