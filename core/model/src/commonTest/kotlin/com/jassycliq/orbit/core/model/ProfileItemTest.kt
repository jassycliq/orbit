package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileItemTest {
    private val comment = ProfileItem.CommentItem(
        UserComment(
            id = "c1", author = "me", body = "hi", score = 10, createdUtcSeconds = 0, subreddit = "pics",
            postId = "p1", postTitle = "Title", permalink = "/r/pics/comments/p1/_/c1/",
            vote = VoteDirection.Up, isSaved = false,
        ),
    )

    @Test
    fun votingAdjustsTheScoreFromThePreviousVote() {
        val down = comment.withVote(VoteDirection.Down)
        assertEquals(VoteDirection.Down, down.vote)
        assertEquals(8, (down as ProfileItem.CommentItem).comment.score)
        assertEquals(9, (comment.withVote(VoteDirection.None) as ProfileItem.CommentItem).comment.score)
    }

    @Test
    fun savingKeepsTheRef() {
        val saved = comment.withSaved(true)
        assertTrue(saved.isSaved)
        assertEquals(ContentRef.Comment("c1"), saved.ref)
    }
}
