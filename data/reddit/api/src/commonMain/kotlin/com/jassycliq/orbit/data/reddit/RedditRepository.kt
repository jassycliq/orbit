package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.ApiKeyMissingException
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection

/**
 * Reddit read/write operations. Everything throws [RedditClientIdMissingException] when no client id is
 * configured. Reads work signed out (app-only token); writes throw [NotSignedInException] unless a user is
 * signed in.
 */
interface RedditRepository {
    /** [subreddit] null = the front page (subscriptions when signed in, popular otherwise). */
    suspend fun feed(subreddit: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post>

    /**
     * The post and its comments. With [commentId], only that comment's thread: its replies plus up to
     * [context] parents above it (Reddit caps this at 8), for permalinks and inbox replies.
     */
    suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String? = null, context: Int = 0): PostWithComments

    /**
     * Follows a Reddit share link (`/r/<sub>/s/<id>`, `reddit.app.link/...`) to the permalink it hides and
     * returns that URL. Throws when Reddit doesn't redirect anywhere.
     */
    suspend fun resolveShareLink(url: String): String

    /** Expands a "load more comments" stub into its comments (re-nested under their parents). */
    suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode>

    suspend fun vote(fullname: String, direction: VoteDirection)

    suspend fun setSaved(fullname: String, saved: Boolean)

    /** Hides a post from listings (Reddit-side, so it syncs), or unhides it. */
    suspend fun setHidden(fullname: String, hidden: Boolean)

    /** Hides several posts at once: Reddit's /api/hide takes a comma-separated list of fullnames. */
    suspend fun hideAll(fullnames: List<String>) {
        fullnames.chunked(HIDE_BATCH).forEach { setHidden(it.joinToString(","), hidden = true) }
    }

    suspend fun user(username: String): UserProfile

    /**
     * One page of a user's [section]. [sort]/[time] apply to sortable sections only. Private sections
     * (saved, upvoted, hidden) only work for the signed-in user.
     */
    suspend fun userListing(
        username: String,
        section: ProfileSection,
        sort: ProfileSort,
        time: TimeRange?,
        after: String?,
    ): Page<ProfileItem>

    /** Posts by id (no `t3_` prefix), in the order given; ids Reddit no longer has are skipped. */
    suspend fun postsByIds(ids: List<String>): List<Post>

    /** Follows or unfollows [username] (subscribes to their `u_` profile). */
    suspend fun setFollowing(username: String, following: Boolean)

    suspend fun setFriend(username: String, friend: Boolean)

    /** Blocks or unblocks [username]. Blocking needs the `account` scope (granted at sign-in). */
    suspend fun setBlocked(username: String, blocked: Boolean)

    /** Your Reddit friends list, A-Z. */
    suspend fun friends(): List<Friend>

    suspend fun searchSubreddits(query: String): List<Subreddit>

    suspend fun subscriptions(): List<Subreddit>

    /** Posts a comment under [parentFullname] (a `t3_` post or `t1_` comment) and returns it as Reddit stored it. */
    suspend fun reply(parentFullname: String, markdown: String): CommentNode.Comment

    /** Edits the text of your own comment or self post; returns the stored markdown. */
    suspend fun editText(fullname: String, markdown: String): String

    /** Deletes your own comment or post. */
    suspend fun delete(fullname: String)

    /** Submits a new post and returns its id (without the `t3_` prefix). */
    suspend fun submitPost(submission: PostSubmission): String
}

class NotSignedInException : IllegalStateException("Sign in to Reddit to do that.")

/**
 * No Reddit client id is configured. Reddit closed its keyless `.json` endpoints (May 2026) and RSS
 * (November 2026), so nothing on Reddit works without one; screens show a pointer to Settings › API keys.
 */
class RedditClientIdMissingException :
    ApiKeyMissingException("Reddit", "Add a Reddit client ID in Settings › API keys to use Reddit.")

private const val HIDE_BATCH = 50

class RedditApiException(val status: Int, message: String) : IllegalStateException(message)
