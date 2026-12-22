package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CommentTreeRefreshTest {
    private fun c(id: String, created: Long, vararg replies: CommentNode, depth: Int = 0, score: Int = 1) = CommentNode.Comment(
        id = id, depth = depth, author = "a", body = id, score = score, createdUtcSeconds = created,
        isSubmitter = false, isStickied = false, vote = VoteDirection.None, isSaved = false, flair = null,
        replies = replies.toList(),
    )

    private fun ids(tree: List<CommentNode>) = CommentTree.flatten(tree, emptySet()).map { it.node.id }

    @Test
    fun scoresChangeInPlaceWhenTheSourceReordersThem() {
        val shown = listOf(c("a", 1, c("a1", 2, depth = 1)), c("b", 3))
        val refreshed = CommentTree.refresh(shown, listOf(c("b", 3, score = 9), c("a", 1, c("a1", 2, depth = 1, score = 5))))
        assertEquals(listOf("a", "a1", "b"), ids(refreshed.tree))
        assertEquals(listOf(1, 5, 9), CommentTree.flatten(refreshed.tree, emptySet()).map { (it.node as CommentNode.Comment).score })
        assertEquals(emptyList(), refreshed.newIds)
    }

    @Test
    fun newCommentsAreCountedNotInserted() {
        val shown = listOf(c("a", 1), c("b", 3))
        val refreshed = CommentTree.refresh(shown, listOf(c("new", 5), c("a", 1, c("reply", 4, depth = 1)), c("b", 3)))
        assertEquals(listOf("a", "b"), ids(refreshed.tree))
        assertEquals(listOf("new", "reply"), refreshed.newIds)
    }

    /** Behind a "load more" row, or older than what's shown: the source only picked differently this time. */
    @Test
    fun commentsThatWereThereBeforeArentNew() {
        val shown = listOf(c("a", 5), CommentNode.More("m", 0, "t3_p", 1, listOf("folded")))
        assertEquals(emptyList(), CommentTree.refresh(shown, listOf(c("a", 5), c("folded", 9), c("older", 2))).newIds)
    }

    @Test
    fun expandedRepliesStay() {
        val shown = listOf(c("a", 1, c("expanded", 2, depth = 1)))
        assertEquals(listOf("a", "expanded"), ids(CommentTree.refresh(shown, listOf(c("a", 1))).tree))
    }
}
