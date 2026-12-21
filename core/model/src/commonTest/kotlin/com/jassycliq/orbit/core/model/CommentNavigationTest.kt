package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommentNavigationTest {
    private fun c(id: String, depth: Int, created: Long = 0, author: String = "a", stickied: Boolean = false, replies: List<CommentNode> = emptyList()) =
        CommentNode.Comment(
            id = id, depth = depth, author = author, body = id, score = 1, createdUtcSeconds = created,
            isSubmitter = false, isStickied = stickied, vote = VoteDirection.None, isSaved = false, flair = null,
            replies = replies,
        )

    // a(old) > a1(new) > a1x(new, mine); a2(old); b(new); c(old)
    private val tree = listOf(
        c("a", 0, 10, replies = listOf(c("a1", 1, 200, replies = listOf(c("a1x", 2, 300, author = "me"))), c("a2", 1, 20))),
        c("b", 0, 150),
        c("c", 0, 30),
    )
    private val marks = CommentMarks(newSinceSeconds = 100, me = "Me")

    @Test
    fun shareThreadAddsParentsAndReplies() {
        assertEquals(listOf("a1"), CommentTree.shareThread(tree, "a1", parents = false, replyDepth = 0).map { it.id })
        assertEquals(listOf("a", "a1"), CommentTree.shareThread(tree, "a1", parents = true, replyDepth = 0).map { it.id })
        assertEquals(listOf("a", "a1", "a1x"), CommentTree.shareThread(tree, "a1", parents = true, replyDepth = 1).map { it.id })
        assertEquals(listOf("a", "a1", "a2"), CommentTree.shareThread(tree, "a", parents = true, replyDepth = 1).map { it.id })
        assertEquals(listOf("a", "a1", "a1x", "a2"), CommentTree.shareThread(tree, "a", parents = false, replyDepth = 5).map { it.id })
        assertEquals(emptyList(), CommentTree.shareThread(tree, "zz", parents = true, replyDepth = 1))
        assertEquals(2, CommentTree.replyLevels(tree, "a"))
        assertEquals(0, CommentTree.replyLevels(tree, "b"))
    }

    @Test
    fun parentIndexFindsTheCommentAbove() {
        val rows = CommentTree.flatten(tree, emptySet(), CommentMarks())
        val ids = rows.map { it.node.id }
        assertEquals(ids.indexOf("a1"), CommentTree.parentIndex(rows, ids.indexOf("a1x")))
        assertEquals(ids.indexOf("a"), CommentTree.parentIndex(rows, ids.indexOf("a2")))
        assertEquals(null, CommentTree.parentIndex(rows, ids.indexOf("b")))
    }

    @Test
    fun marksNewCommentsButNotYourOwn() {
        val rows = CommentTree.flatten(tree, emptySet(), marks)
        assertEquals(listOf("a1", "b"), rows.filter { it.isNew }.map { it.node.id })
    }

    @Test
    fun noPreviousVisitMeansNothingIsNew() {
        assertTrue(CommentTree.flatten(tree, emptySet(), CommentMarks()).none { it.isNew })
    }

    @Test
    fun marksTheFocusedComment() {
        val rows = CommentTree.flatten(tree, emptySet(), CommentMarks(focusedId = "a2"))
        assertEquals(listOf("a2"), rows.filter { it.isFocused }.map { it.node.id })
    }

    @Test
    fun jumpsBetweenThreadsBothWays() {
        val rows = CommentTree.flatten(tree, emptySet()) // a, a1, a1x, a2, b, c
        assertEquals(0, CommentTree.jumpTarget(rows, -1, JumpMode.Threads, forward = true))
        assertEquals(4, CommentTree.jumpTarget(rows, 2, JumpMode.Threads, forward = true))
        assertEquals(0, CommentTree.jumpTarget(rows, 2, JumpMode.Threads, forward = false))
        assertEquals(4, CommentTree.jumpTarget(rows, 5, JumpMode.Threads, forward = false))
        assertEquals(null, CommentTree.jumpTarget(rows, 0, JumpMode.Threads, forward = false))
    }

    @Test
    fun newCommentModeStepsThroughNewComments() {
        val rows = CommentTree.flatten(tree, emptySet(), marks)
        assertEquals(1, CommentTree.jumpTarget(rows, -1, JumpMode.NewComments, forward = true))
        assertEquals(4, CommentTree.jumpTarget(rows, 1, JumpMode.NewComments, forward = true))
        assertEquals(1, CommentTree.jumpTarget(rows, 4, JumpMode.NewComments, forward = false))
    }

    @Test
    fun newCommentModeFallsBackToThreadsWhenNothingIsNew() {
        val rows = CommentTree.flatten(tree, emptySet())
        assertEquals(4, CommentTree.jumpTarget(rows, 0, JumpMode.NewComments, forward = true))
    }

    @Test
    fun collapseChildCommentsTargetsTopLevelParents() {
        assertEquals(setOf("a"), CommentTree.topLevelParentIds(tree))
    }

    @Test
    fun autoCollapsesAutoModeratorAndStickied() {
        val roots = listOf(c("mod", 0, author = "AutoModerator"), c("pin", 0, stickied = true), c("x", 0))
        assertEquals(setOf("mod", "pin"), CommentTree.autoCollapsedIds(roots, autoModerator = true, stickied = true))
        assertEquals(setOf("mod"), CommentTree.autoCollapsedIds(roots, autoModerator = true, stickied = false))
        assertTrue(CommentTree.autoCollapsedIds(roots, autoModerator = false, stickied = false).isEmpty())
    }

    @Test
    fun autoCollapsesBlockedUsersWhenAsked() {
        val blocked = c("b", 0).copy(authorBlocked = true)
        val roots = listOf(c("x", 0, replies = listOf(blocked.copy(id = "nested", depth = 1))), blocked)
        assertEquals(setOf("nested", "b"), CommentTree.autoCollapsedIds(roots, autoModerator = false, stickied = false, blocked = true))
        assertTrue(CommentTree.autoCollapsedIds(roots, autoModerator = false, stickied = false, blocked = false).isEmpty())
    }

    @Test
    fun normalizesContextDepths() {
        val roots = listOf(c("p", 3, replies = listOf(c("q", 4))))
        val rows = CommentTree.flatten(CommentTree.normalizeDepth(roots), emptySet())
        assertEquals(listOf(0, 1), rows.map { it.node.depth })
    }

    @Test
    fun visitLogRecordsAndCaps() {
        var raw: String? = null
        raw = VisitLog.record(raw, "p1", 10, max = 2)
        raw = VisitLog.record(raw, "p2", 20, max = 2)
        raw = VisitLog.record(raw, "p1", 30, max = 2)
        raw = VisitLog.record(raw, "p3", 40, max = 2)
        val visits = VisitLog.decode(raw)
        assertEquals(listOf("p1", "p3"), visits.keys.toList())
        assertEquals(30L, visits["p1"])
        assertFalse("p2" in visits)
    }

    @Test
    fun visitLogIgnoresGarbage() {
        assertEquals(mapOf("ok" to 5L), VisitLog.decode("ok:5;bad;:7;x:y").toMap())
    }
}
