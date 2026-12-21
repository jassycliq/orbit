package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.VoteDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class ProfileJsonTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesUserAbout() {
        val user = RedditJson.userAbout(json.parseToJsonElement(ABOUT))
        assertEquals("spez", user.name)
        assertEquals(1500, user.totalKarma)
        assertEquals("https://styles.redditmedia.com/avatar.png", user.iconUrl)
        assertEquals("CEO", user.description)
        assertTrue(user.isFriend)
        assertFalse(user.isSuspended)
        assertTrue(user.isFollowing)
        assertFalse(user.isBlocked)
    }

    @Test
    fun parsesUserSearch() {
        val users = RedditJson.userListing(json.parseToJsonElement(USER_SEARCH))
        assertEquals(listOf("spez", "kn0thing"), users.map { it.name })
        assertEquals(1500, users.first().totalKarma)
    }

    @Test
    fun parsesFriendsList() {
        val friends = RedditJson.friends(json.parseToJsonElement(FRIENDS))
        assertEquals(listOf("alice", "Bob"), friends.map { it.name })
        assertEquals(1700000000L, friends.first().sinceUtcSeconds)
        // The array-wrapped shape parses the same.
        assertEquals(friends, RedditJson.friends(json.parseToJsonElement("[$FRIENDS]")))
    }

    @Test
    fun readsAccountFullname() {
        assertEquals("t2_abc", RedditJson.accountFullname(json.parseToJsonElement("""{"id": "abc", "name": "me"}""")))
    }

    @Test
    fun parsesMixedOverviewListing() {
        val page = RedditJson.profileListing(json.parseToJsonElement(OVERVIEW))
        assertEquals("t1_next", page.after)
        assertEquals(2, page.items.size)

        val post = assertIs<ProfileItem.PostItem>(page.items[0])
        assertEquals("A post", post.post.title)
        assertFalse(post.isHidden)

        val comment = assertIs<ProfileItem.CommentItem>(page.items[1]).comment
        assertEquals("c1", comment.id)
        assertEquals("p9", comment.postId)
        assertEquals("Parent title", comment.postTitle)
        assertEquals(VoteDirection.Down, comment.vote)
        assertTrue(comment.isSaved)
    }

    @Test
    fun hiddenListingMarksPostsHidden() {
        val page = RedditJson.profileListing(json.parseToJsonElement(OVERVIEW), hidden = true)
        assertTrue(assertIs<ProfileItem.PostItem>(page.items[0]).isHidden)
    }

    private companion object {
        const val ABOUT = """
        {"kind": "t2", "data": {
          "name": "spez", "link_karma": 1000, "comment_karma": 500, "created_utc": 1118030400.0,
          "icon_img": "https://styles.redditmedia.com/old.png?width=256&s=abc",
          "snoovatar_img": "https://styles.redditmedia.com/avatar.png",
          "is_friend": true, "subreddit": {"public_description": "CEO", "user_is_subscriber": true}
        }}
        """

        // A suspended account comes back with only its name; anything without a name is skipped.
        const val USER_SEARCH = """
        {"kind": "Listing", "data": {"after": null, "children": [
          $ABOUT,
          {"kind": "t2", "data": {"name": "kn0thing", "is_suspended": true}},
          {"kind": "t2", "data": {}},
          {"kind": "t5", "data": {"display_name": "pics"}}
        ]}}
        """

        const val FRIENDS = """
        {"kind": "UserList", "data": {"children": [
          {"date": 1700000500.0, "rel_id": "r9_2", "name": "Bob", "id": "t2_b"},
          {"date": 1700000000.0, "rel_id": "r9_1", "name": "alice", "id": "t2_a"}
        ]}}
        """

        const val OVERVIEW = """
        {"kind": "Listing", "data": {"after": "t1_next", "children": [
          {"kind": "t3", "data": {"id": "p1", "title": "A post", "author": "spez", "subreddit": "pics",
            "score": 10, "num_comments": 2, "created_utc": 1700000000, "permalink": "/r/pics/comments/p1/",
            "url": "https://example.com", "domain": "example.com", "is_self": false}},
          {"kind": "t1", "data": {"id": "c1", "author": "spez", "body": "hi", "score": 3,
            "created_utc": 1700000100, "subreddit": "pics", "link_id": "t3_p9", "link_title": "Parent title",
            "permalink": "/r/pics/comments/p9/_/c1/", "likes": false, "saved": true}}
        ]}}
        """
    }
}
