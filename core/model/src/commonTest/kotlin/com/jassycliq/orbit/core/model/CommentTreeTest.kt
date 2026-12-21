package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CommentTreeTest {
    private fun c(id: String, depth: Int, vararg replies: CommentNode) = CommentNode.Comment(
        id = id, depth = depth, author = "a", body = id, score = 1, createdUtcSeconds = 0,
        isSubmitter = false, isStickied = false, vote = VoteDirection.None, isSaved = false, flair = null,
        replies = replies.toList(),
    )

    private val tree = listOf(
        c("a", 0, c("a1", 1, c("a1x", 2)), c("a2", 1)),
        c("b", 0),
    )

    @Test
    fun flattensDepthFirst() {
        assertEquals(listOf("a", "a1", "a1x", "a2", "b"), CommentTree.flatten(tree, emptySet()).map { it.node.id })
    }

    @Test
    fun collapsedCommentHidesDescendantsButStaysVisible() {
        val rows = CommentTree.flatten(tree, setOf("a1"))
        assertEquals(listOf("a", "a1", "a2", "b"), rows.map { it.node.id })
        assertEquals(1, rows[1].hiddenCount)
        assertEquals("a", rows[1].topLevelId)
    }

    @Test
    fun jumpsToNextTopLevel() {
        val rows = CommentTree.flatten(tree, emptySet())
        assertEquals(4, CommentTree.nextTopLevelIndex(rows, 1))
        assertEquals(null, CommentTree.nextTopLevelIndex(rows, 4))
    }

    @Test
    fun replacesMoreStub() {
        val withMore = listOf(c("a", 0, CommentNode.More("m", 1, "t1_a", 2, listOf("x", "y"))))
        val replaced = CommentTree.replaceMore(withMore, "m", listOf(c("x", 1), c("y", 1)))
        assertEquals(listOf("a", "x", "y"), CommentTree.flatten(replaced, emptySet()).map { it.node.id })
    }
}
