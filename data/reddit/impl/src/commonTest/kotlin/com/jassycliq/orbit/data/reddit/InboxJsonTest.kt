package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.CommentLink
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.VoteDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class InboxJsonTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesMixedInboxListing() {
        val page = InboxJson.listing(json.parseToJsonElement(LISTING))
        assertEquals("t1_next", page.after)
        assertEquals(3, page.items.size)

        val reply = page.items[0]
        assertEquals(InboxItem.Kind.CommentReply, reply.kind)
        assertEquals("t1_c1", reply.ref.fullname)
        assertTrue(reply.isUnread)
        assertEquals(VoteDirection.Up, reply.vote)
        assertEquals("A post", reply.postTitle)
        assertEquals(CommentLink("kotlin", "p1", "c1"), reply.target)
        assertNull(reply.threadId)

        assertEquals(InboxItem.Kind.Mention, page.items[1].kind)

        val message = page.items[2]
        assertEquals(InboxItem.Kind.Message, message.kind)
        assertEquals("t4_m2", message.ref.fullname)
        assertEquals("m1", message.threadId)
        assertEquals("me", message.recipient)
    }

    @Test
    fun parsesThreadOldestFirst() {
        val thread = InboxJson.thread(json.parseToJsonElement(THREAD), "m1")
        assertEquals("Hello", thread.subject)
        assertEquals(listOf("m1", "m2", "m3"), thread.messages.map { it.id })
        assertEquals("friend", thread.partner("me"))
        assertEquals(listOf("t4_m3"), thread.unreadIds.map { it.fullname })
    }

    @Test
    fun replyErrorsThrow() {
        assertFailsWith<RedditApiException> {
            InboxJson.postedReply(json.parseToJsonElement("""{"json":{"errors":[["RATELIMIT","slow down","ratelimit"]]}}"""))
        }
        val posted = InboxJson.postedReply(
            json.parseToJsonElement(
                """{"json":{"errors":[],"data":{"things":[{"kind":"t4","data":{"id":"m9","author":"me","dest":"friend","subject":"re: Hello","body":"ok","created_utc":5,"new":false,"was_comment":false,"first_message_name":"t4_m1"}}]}}}""",
            ),
        )
        assertEquals("m9", posted?.id)
        assertEquals("m1", posted?.threadId)
    }

    @Test
    fun readsInboxCount() {
        assertEquals(4, InboxJson.inboxCount(json.parseToJsonElement("""{"name":"me","inbox_count":4}""")))
    }

    private companion object {
        val LISTING = """
        {"kind":"Listing","data":{"after":"t1_next","children":[
          {"kind":"t1","data":{"id":"c1","name":"t1_c1","author":"bob","subject":"comment reply","body":"hi",
            "subreddit":"kotlin","link_title":"A post","created_utc":100,"new":true,"was_comment":true,
            "context":"/r/kotlin/comments/p1/a_post/c1/?context=3","score":3,"likes":true,"type":"comment_reply"}},
          {"kind":"t1","data":{"id":"c2","author":"amy","subject":"username mention","body":"u/me",
            "subreddit":"pics","created_utc":90,"new":false,"was_comment":true,
            "context":"/r/pics/comments/p2/x/c2/?context=3","score":1,"likes":null,"type":"username_mention"}},
          {"kind":"t4","data":{"id":"m2","author":"friend","dest":"me","subject":"re: Hello","body":"yo",
            "created_utc":80,"new":false,"was_comment":false,"first_message_name":"t4_m1","replies":""}}
        ]}}
        """.trimIndent()

        val THREAD = """
        {"kind":"Listing","data":{"children":[
          {"kind":"t4","data":{"id":"m1","author":"me","dest":"friend","subject":"Hello","body":"hey",
            "created_utc":10,"new":false,"was_comment":false,"first_message_name":null,
            "replies":{"kind":"Listing","data":{"children":[
              {"kind":"t4","data":{"id":"m3","author":"friend","dest":"me","subject":"re: Hello","body":"later",
                "created_utc":30,"new":true,"was_comment":false,"first_message_name":"t4_m1"}},
              {"kind":"t4","data":{"id":"m2","author":"friend","dest":"me","subject":"re: Hello","body":"yo",
                "created_utc":20,"new":false,"was_comment":false,"first_message_name":"t4_m1"}}
            ]}}}}
        ]}}
        """.trimIndent()
    }
}
