package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InboxTest {
    private fun item(id: String, kind: InboxItem.Kind, unread: Boolean, author: String = "a", recipient: String? = null) = InboxItem(
        id = id, kind = kind, author = author, recipient = recipient, subject = "s", body = "b", subreddit = null,
        postTitle = null, createdUtcSeconds = 0, isUnread = unread, score = 1, vote = VoteDirection.None,
        target = null, threadId = null,
    )

    @Test
    fun parsesCommentContext() {
        assertEquals(
            CommentLink("kotlin", "abc12", "def34"),
            CommentLink.parse("/r/kotlin/comments/abc12/some_title/def34/?context=3"),
        )
        assertEquals(CommentLink("pics", "abc12", null), CommentLink.parse("/r/pics/comments/abc12/title/"))
        assertNull(CommentLink.parse("/message/messages/xyz"))
    }

    @Test
    fun kindsFromSubjectAndType() {
        assertEquals(InboxItem.Kind.Message, InboxKinds.of(false, "post reply", null))
        assertEquals(InboxItem.Kind.PostReply, InboxKinds.of(true, "post reply", null))
        assertEquals(InboxItem.Kind.Mention, InboxKinds.of(true, "username mention", null))
        assertEquals(InboxItem.Kind.CommentReply, InboxKinds.of(true, "comment reply", null))
    }

    @Test
    fun refsFollowTheKind() {
        assertEquals(ContentRef.Message("x"), item("x", InboxItem.Kind.Message, false).ref)
        assertEquals(ContentRef.Comment("x"), item("x", InboxItem.Kind.Mention, false).ref)
    }

    @Test
    fun markingReadCountsOnlyChangedRows() {
        val items = listOf(
            item("a", InboxItem.Kind.Message, unread = true),
            item("b", InboxItem.Kind.CommentReply, unread = false),
            item("c", InboxItem.Kind.CommentReply, unread = true),
        )
        val (read, delta) = items.withRead(setOf(ContentRef.Message("a"), ContentRef.Comment("b")), read = true)
        assertEquals(-1, delta)
        assertEquals(listOf(false, false, true), read.map { it.isUnread })

        val (unread, back) = read.withRead(setOf(ContentRef.Message("a")), read = false)
        assertEquals(1, back)
        assertEquals(true, unread.first().isUnread)
    }

    @Test
    fun threadPartnerIsTheOtherPerson() {
        val thread = MessageThread(
            "a", "hi",
            listOf(
                item("a", InboxItem.Kind.Message, false, author = "me", recipient = "friend"),
                item("b", InboxItem.Kind.Message, true, author = "friend", recipient = "me"),
            ),
        )
        assertEquals("friend", thread.partner("me"))
        assertEquals(listOf(ContentRef.Message("b")), thread.unreadIds)
    }
}
