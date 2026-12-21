package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReadMarkingTest {
    private val posts = listOf(feedPost("a", stickied = true), feedPost("b"), feedPost("c"), feedPost("d"), feedPost("e"))

    @Test
    fun scrollingDownMarksRowsThatLeftThroughTheTop() {
        val marked = ReadMarking.scrolledPast(posts, fromIndex = 0, toIndex = 3, readIds = setOf("c"))
        assertEquals(listOf("b"), marked.map { it.id }) // "a" is stickied, "c" already read
    }

    @Test
    fun scrollingUpOrOutOfRangeMarksNothing() {
        assertTrue(ReadMarking.scrolledPast(posts, 3, 1, emptySet()).isEmpty())
        assertEquals(listOf("e"), ReadMarking.scrolledPast(posts, 4, 40, emptySet()).map { it.id })
        assertTrue(ReadMarking.scrolledPast(posts, 9, 12, emptySet()).isEmpty())
    }

    @Test
    fun readPostsKeepsStickiedAndHideAboveTakesEverythingBefore() {
        assertEquals(listOf("d"), ReadMarking.readPosts(posts, setOf("a", "d")).map { it.id })
        assertEquals(listOf("a", "b"), ReadMarking.postsAbove(posts, posts[2]).map { it.id })
        assertTrue(ReadMarking.postsAbove(posts, posts[0]).isEmpty())
    }
}
