package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CommentTreeWriteTest {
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
    fun replyToPostGoesFirstAtTopLevel() {
        val result = CommentTree.insertReply(tree, null, c("new", 7))
        assertEquals(listOf("new", "a", "b"), result.map { it.id })
        assertEquals(0, result[0].depth)
    }

    @Test
    fun replyToCommentGoesFirstUnderItOneLevelDeeper() {
        val result = CommentTree.insertReply(tree, "a1", c("new", 0))
        val rows = CommentTree.flatten(result, emptySet())
        assertEquals(listOf("a", "a1", "new", "a1x", "a2", "b"), rows.map { it.node.id })
        assertEquals(2, rows[2].node.depth)
    }

    @Test
    fun deletingALeafRemovesIt() {
        val result = CommentTree.delete(tree, "a2")
        assertEquals(listOf("a", "a1", "a1x", "b"), CommentTree.flatten(result, emptySet()).map { it.node.id })
    }

    @Test
    fun deletingACommentWithRepliesLeavesAPlaceholder() {
        val result = CommentTree.delete(tree, "a1")
        val placeholder = CommentTree.find(result, "a1")!!
        assertEquals(CommentTree.DELETED, placeholder.body)
        assertEquals(CommentTree.DELETED, placeholder.author)
        assertEquals(listOf("a1x"), placeholder.replies.map { it.id })
    }

    @Test
    fun findsNestedComments() {
        assertEquals("a1x", CommentTree.find(tree, "a1x")?.id)
        assertNull(CommentTree.find(tree, "zzz"))
    }
}
