package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommentToolsTest {
    private fun c(id: String, body: String = id, author: String = "a", created: Long = 0, replies: List<CommentNode> = emptyList(), depth: Int = 0) =
        CommentNode.Comment(
            id = id, depth = depth, author = author, body = body, score = 1, createdUtcSeconds = created,
            isSubmitter = false, isStickied = false, vote = VoteDirection.None, isSaved = false, flair = null,
            replies = replies,
        )

    private val tree = listOf(
        c("a", "Hello world", replies = listOf(c("a1", "nothing here", author = "Worldly", depth = 1), c("a2", "hello again", depth = 1))),
        c("b", "bye"),
        c("c", "HELLO"),
    )

    @Test
    fun findMatchesTextAndAuthorInThreadOrder() {
        assertEquals(listOf("a", "a2", "c"), CommentFind.matches(tree, "hello"))
        assertEquals(listOf("a", "a1"), CommentFind.matches(tree, " world "))
        assertEquals(emptyList(), CommentFind.matches(tree, "  "))
    }

    @Test
    fun findWrapsBothWays() {
        val find = CommentFind().search(tree, "hello")
        assertEquals("a", find.currentId)
        assertEquals("a2", find.next().currentId)
        assertEquals("a", find.next().next().next().currentId)
        assertEquals("c", find.previous().currentId)
        val none = CommentFind().search(tree, "zzz")
        assertNull(none.currentId)
        assertEquals(none, none.next())
    }

    @Test
    fun refiningTheQueryKeepsTheSelectedMatch() {
        val onA2 = CommentFind().search(tree, "hell").next()
        assertEquals("a2", onA2.currentId)
        assertEquals("a2", onA2.search(tree, "hello").currentId)
        // a2 no longer matches: back to the first.
        assertEquals("a", onA2.search(tree, "world").currentId)
    }

    @Test
    fun revealIdsListsAncestorsAndTheComment() {
        assertEquals(setOf("a", "a2"), CommentTree.revealIds(tree, "a2"))
        assertEquals(setOf("b"), CommentTree.revealIds(tree, "b"))
        assertTrue(CommentTree.revealIds(tree, "zz").isEmpty())
    }

    @Test
    fun mergeNewestPrependsOnlyUnseenTopLevelComments() {
        val newest = listOf(c("x", created = 50), c("b"), c("y", created = 90))
        val (merged, added) = CommentTree.mergeNewest(tree, newest)
        assertEquals(listOf("y", "x"), added)
        assertEquals(listOf("y", "x", "a", "b", "c"), merged.map { it.id })
        val (same, none) = CommentTree.mergeNewest(tree, listOf(c("a")))
        assertEquals(tree, same)
        assertTrue(none.isEmpty())
    }

    @Test
    fun liveInsertedCommentsCountAsNewExceptYourOwn() {
        val marks = CommentMarks(me = "me", alsoNew = setOf("b", "m"))
        val rows = CommentTree.flatten(tree + c("m", author = "Me"), emptySet(), marks)
        assertEquals(listOf("b"), rows.filter { it.isNew }.map { it.node.id })
    }

    @Test
    fun sortPrecedenceFollowsApollo() {
        val all = CommentSort.entries
        fun resolve(suggested: CommentSort? = null, ignore: Boolean = false, post: CommentSort? = null, sub: CommentSort? = null, offered: List<CommentSort> = all) =
            CommentSortChoice.resolve(CommentSort.Top, offered, suggested, ignore, post, sub)
        assertEquals(CommentSort.Top, resolve())
        assertEquals(CommentSort.Old, resolve(sub = CommentSort.Old))
        assertEquals(CommentSort.QA, resolve(suggested = CommentSort.QA, sub = CommentSort.Old))
        assertEquals(CommentSort.Old, resolve(suggested = CommentSort.QA, ignore = true, sub = CommentSort.Old))
        assertEquals(CommentSort.New, resolve(suggested = CommentSort.QA, post = CommentSort.New))
        // Lemmy has no Q&A: the suggestion is skipped.
        assertEquals(CommentSort.Top, resolve(suggested = CommentSort.QA, offered = all - CommentSort.QA))
        assertEquals(CommentSort.New, CommentSortChoice.resolve(CommentSort.QA, listOf(CommentSort.New), null, false, null, null))
    }

    @Test
    fun sortMemoryKeepsTheNewestEntries() {
        var raw: String? = null
        raw = SortMemoryLog.record(raw, "pics", CommentSort.New, max = 2)
        raw = SortMemoryLog.record(raw, "news", CommentSort.Old, max = 2)
        raw = SortMemoryLog.record(raw, "pics", CommentSort.Top, max = 2)
        raw = SortMemoryLog.record(raw, "aww", CommentSort.QA, max = 2)
        assertEquals(mapOf("pics" to CommentSort.Top, "aww" to CommentSort.QA), SortMemoryLog.decode(raw))
        assertEquals(mapOf("ok" to CommentSort.New), SortMemoryLog.decode("ok=New;bad=Nope;=Top"))
    }
}
