package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.VoteDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class LemmyJsonTest {
    private val mapper = LemmyJson("https://lemmy.world")

    private fun obj(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private fun postView(url: String? = null, contentType: String? = null, myVote: Int? = null) = obj(
        """
        {
          "post": {"id": 42, "name": "Hello", "body": "text", "creator_id": 7, "published": "2026-12-20T06:35:42.309036Z",
                   "nsfw": false, "featured_community": true ${url?.let { ""","url": "$it"""" } ?: ""}
                   ${contentType?.let { ""","url_content_type": "$it"""" } ?: ""}, "thumbnail_url": "https://lemmy.world/pictrs/t.jpg"},
          "creator": {"id": 7, "name": "alice", "actor_id": "https://lemmy.ml/u/alice"},
          "community": {"id": 3, "name": "technology", "actor_id": "https://lemmy.world/c/technology", "nsfw": false},
          "counts": {"score": 12, "comments": 4},
          "saved": true ${myVote?.let { ""","my_vote": $it""" } ?: ""}
        }
        """,
    )

    @Test
    fun mapsAPost() {
        val post = mapper.post(postView(url = "https://example.com/a", myVote = 1))
        assertEquals("42", post.id)
        assertEquals("Hello", post.title)
        assertEquals("alice@lemmy.ml", post.author) // from another instance
        assertEquals("technology", post.subreddit) // local community
        assertEquals(12, post.score)
        assertEquals(4, post.commentCount)
        assertEquals("https://lemmy.world/post/42", post.permalink)
        assertEquals("https://lemmy.world/post/42", post.webUrl)
        assertEquals("example.com", post.domain)
        assertEquals(VoteDirection.Up, post.vote)
        assertTrue(post.isSaved)
        assertTrue(post.isStickied)
        assertEquals(1_797_748_542L, post.createdUtcSeconds)
        assertIs<Media.Link>(post.media)
    }

    @Test
    fun upvoteRatioAndEditTimeComeFromCountsAndUpdated() {
        val view = obj(
            """
            {
              "post": {"id": 1, "name": "x", "published": "2026-12-20T06:35:42Z", "updated": "2026-12-20T07:35:42Z"},
              "creator": {"id": 7, "name": "alice", "actor_id": "https://lemmy.world/u/alice"},
              "community": {"id": 3, "name": "technology", "actor_id": "https://lemmy.world/c/technology"},
              "counts": {"score": 6, "comments": 0, "upvotes": 9, "downvotes": 3}
            }
            """,
        )
        val post = mapper.post(view)
        assertEquals(0.75f, post.upvoteRatio)
        assertEquals(1_797_748_542L + 3600, post.editedUtcSeconds)
        // Never edited, nobody voted: neither shows.
        val plain = mapper.post(postView())
        assertEquals(null, plain.editedUtcSeconds)
        assertEquals(null, LemmyJson.upvoteRatio(0, 0))
    }

    @Test
    fun textPostsHaveNoMedia() {
        val post = mapper.post(postView())
        assertTrue(post.isSelf)
        assertEquals(Media.None, post.media)
        assertEquals("self.technology", post.domain)
    }

    @Test
    fun imagesAndVideosComeFromTheContentTypeOrExtension() {
        assertIs<Media.Image>(mapper.post(postView(url = "https://lemmy.world/pictrs/image/a.avif", contentType = "image/avif")).media)
        assertIs<Media.Image>(mapper.post(postView(url = "https://files.example/pic.PNG")).media)
        // GIF files have no transcode on Lemmy: they're animated images, by extension or by content type.
        assertTrue(assertIs<Media.Image>(mapper.post(postView(url = "https://lemmy.world/pictrs/image/a.gif")).media).animated)
        assertTrue(assertIs<Media.Image>(mapper.post(postView(url = "https://lemmy.world/pictrs/image/abc", contentType = "image/gif")).media).animated)
        assertFalse(assertIs<Media.Image>(mapper.post(postView(url = "https://files.example/pic.PNG")).media).animated)
        assertIs<Media.Video>(mapper.post(postView(url = "https://files.example/clip.webm")).media)
        // Known hosts go through the shared media links, like on Reddit.
        assertIs<Media.Hosted>(mapper.post(postView(url = "https://imgur.com/a/abc12")).media)
    }

    private fun commentView(id: Long, path: String, childCount: Int = 0, creatorId: Long = 9) = obj(
        """
        {
          "comment": {"id": $id, "creator_id": $creatorId, "post_id": 42, "content": "c$id", "path": "$path",
                      "published": "2026-12-21T03:55:51.559462Z", "deleted": false, "removed": false, "distinguished": false},
          "creator": {"id": $creatorId, "name": "bob", "actor_id": "https://lemmy.world/u/bob"},
          "post": {"id": 42, "creator_id": 7},
          "community": {"name": "technology", "actor_id": "https://lemmy.world/c/technology"},
          "counts": {"score": 3, "child_count": $childCount}
        }
        """,
    )

    @Test
    fun commentEditTimeComesFromUpdated() {
        val edited = obj(
            """
            {
              "comment": {"id": 5, "creator_id": 9, "post_id": 42, "content": "c", "path": "0.5",
                          "published": "2026-12-20T06:35:42Z", "updated": "2026-12-20T07:35:42Z"},
              "creator": {"id": 9, "name": "bob", "actor_id": "https://lemmy.world/u/bob"},
              "counts": {"score": 1}
            }
            """,
        )
        assertEquals(1_797_748_542L + 3600, mapper.comment(edited, depth = 0).editedUtcSeconds)
        assertNull(mapper.comment(commentView(1, "0.1"), depth = 0).editedUtcSeconds)
    }

    @Test
    fun moderatedCommunitiesComeFromTheSiteAnswer() {
        val site = obj(
            """
            {"my_user": {"moderates": [
              {"community": {"id": 2, "name": "zeta", "title": "Zeta", "actor_id": "https://lemmy.world/c/zeta"},
               "moderator": {"id": 9, "name": "me", "actor_id": "https://lemmy.world/u/me"}},
              {"community": {"id": 1, "name": "alpha", "title": "Alpha", "actor_id": "https://lemmy.ml/c/alpha"},
               "moderator": {"id": 9, "name": "me", "actor_id": "https://lemmy.world/u/me"}}
            ]}}
            """,
        )
        assertEquals(listOf("alpha@lemmy.ml", "zeta"), mapper.moderatedCommunities(site).map { it.name })
        assertEquals(emptyList(), mapper.moderatedCommunities(obj("{}")))
    }

    @Test
    fun buildsTheTreeFromPaths() {
        val tree = mapper.commentTree(
            listOf(
                commentView(1, "0.1", childCount = 2),
                commentView(2, "0.1.2", childCount = 1),
                commentView(3, "0.1.2.3"),
                commentView(4, "0.4", creatorId = 7),
            ),
        )
        assertEquals(listOf("1", "4"), tree.map { it.id })
        val first = tree[0] as CommentNode.Comment
        assertEquals(0, first.depth)
        val second = first.replies.single() as CommentNode.Comment
        assertEquals(1, second.depth)
        assertEquals(2, (second.replies.single() as CommentNode.Comment).depth)
        assertTrue((tree[1] as CommentNode.Comment).isSubmitter)
    }

    @Test
    fun addsLoadMoreWhereRepliesWereCutOff() {
        val tree = mapper.commentTree(listOf(commentView(1, "0.1", childCount = 5), commentView(2, "0.1.2")))
        val replies = (tree.single() as CommentNode.Comment).replies
        val more = assertIs<CommentNode.More>(replies.last())
        assertEquals("1", more.parentId)
        assertEquals(4, more.count)
        assertEquals(1, more.depth)
    }

    @Test
    fun depthsAreRelativeForASubtree() {
        // A comment's context: the root of the returned list isn't top-level on the post.
        val tree = mapper.commentTree(listOf(commentView(5, "0.1.5", childCount = 1), commentView(6, "0.1.5.6")))
        val root = tree.single() as CommentNode.Comment
        assertEquals("5", root.id)
        assertEquals(0, root.depth)
        assertEquals(1, root.replies.single().depth)
    }

    @Test
    fun inboxRowsCarryTheIdsLemmyNeeds() {
        val reply = obj(
            """
            {
              "comment_reply": {"id": 77, "read": false},
              "comment": {"id": 2, "post_id": 42, "content": "hi", "path": "0.1.2", "published": "2026-12-21T03:55:51Z"},
              "creator": {"id": 9, "name": "bob", "actor_id": "https://lemmy.world/u/bob"},
              "post": {"id": 42, "name": "Hello"},
              "community": {"name": "technology", "actor_id": "https://lemmy.world/c/technology"},
              "counts": {"score": 1}
            }
            """,
        )
        val item = mapper.commentInboxItem(reply, mention = false)
        assertEquals(InboxItem.Kind.CommentReply, item.kind)
        assertTrue(item.isUnread)
        assertEquals(77L, InboxIds.replyId(item.id))
        assertNull(InboxIds.mentionId(item.id))
        assertEquals(2L, ContentRef.Comment(item.id).lemmyId)
        assertEquals("42", item.target?.postId)
        assertEquals("2", item.target?.commentId)

        val message = obj(
            """
            {
              "private_message": {"id": 5, "content": "yo", "read": false, "published": "2026-12-21T03:55:51Z"},
              "creator": {"id": 1, "name": "me", "actor_id": "https://lemmy.world/u/me"},
              "recipient": {"id": 9, "name": "bob", "actor_id": "https://lemmy.world/u/bob"}
            }
            """,
        )
        val sent = mapper.messageInboxItem(message, myPersonId = 1)
        assertEquals("bob", sent.recipient)
        assertEquals("9", sent.threadId)
        assertEquals(9L, InboxIds.partnerId(sent.id))
        assertEquals(5L, ContentRef.Message(sent.id).lemmyId)
        assertTrue(!sent.isUnread) // your own messages never count as unread
    }

    @Test
    fun parsesTimestampsWithAndWithoutAZone() {
        assertEquals(LemmyJson.epochSeconds("2023-06-12T13:08:51.435857Z"), LemmyJson.epochSeconds("2023-06-12T13:08:51.435857"))
        assertEquals(0, LemmyJson.epochSeconds(null))
    }
}
