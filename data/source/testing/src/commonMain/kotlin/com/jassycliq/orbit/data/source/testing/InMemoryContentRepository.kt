package com.jassycliq.orbit.data.source.testing

import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.SourceSetup
import com.jassycliq.orbit.core.model.SourceStatus
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.source.ContentRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A source that answers from what the test puts in it and records what it's asked to do. It starts set up, with
 * every capability and no content. Recorded writes don't change the content. An operation no test needs yet
 * throws; give it a stored answer or a record here when one does.
 */
@Inject
@SingleIn(AppScope::class)
class InMemoryContentRepository : ContentRepository {
    override val status = MutableStateFlow(SourceStatus(SourceKind.Reddit, SourceSetup.Ready))
    override val capabilities = MutableStateFlow(SourceCapabilities.All)

    /** Every feed's posts, and what [postsByIds] finds. */
    var posts: List<Post> = emptyList()

    /** The page for a feed and cursor, for tests where feeds differ or have several pages; by default all of [posts]. */
    var feedPage: (community: String?, after: String?) -> Page<Post> = { _, _ -> Page(posts, after = null) }

    /** The thread a post opens with; suspend in it to hold a load back. */
    var thread: suspend (postId: String, sort: CommentSort) -> PostWithComments = { _, _ -> unanswered("postWithComments") }

    /** While set and not completed, feeds are still loading. */
    var gate: Deferred<Unit>? = null
    var searchResults: List<Post> = emptyList()
    var subscriptions: List<Subreddit> = emptyList()
    var blockedUsers: List<BlockedUser> = emptyList()

    /** Thrown by every write while set, before anything is recorded. */
    var writeFailure: Throwable? = null

    val feedRequests = mutableListOf<FeedRequest>()
    val threadRequests = mutableListOf<Pair<String, CommentSort>>()
    val searches = mutableListOf<SearchRequest>()
    val votes = mutableListOf<Pair<ContentRef, VoteDirection>>()
    val saves = mutableListOf<Pair<ContentRef, Boolean>>()
    val blocks = mutableListOf<Pair<String, Boolean>>()
    val nsfwMarks = mutableListOf<Pair<ContentRef.Post, Boolean>>()
    val deleted = mutableListOf<ContentRef>()

    data class FeedRequest(val community: String?, val sort: FeedSort, val time: TimeRange?, val after: String?)

    data class SearchRequest(val query: String, val community: String?, val sort: SearchSort, val time: TimeRange?, val after: String?)

    override suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post> {
        feedRequests += FeedRequest(community, sort, time, after)
        gate?.await()
        return feedPage(community, after)
    }

    override suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String?, context: Int): PostWithComments {
        threadRequests += postId to sort
        return thread(postId, sort)
    }

    override suspend fun searchPosts(query: String, community: String?, sort: SearchSort, time: TimeRange?, after: String?): Page<Post> {
        searches += SearchRequest(query, community, sort, time, after)
        return Page(searchResults, after = null)
    }

    override suspend fun postsByIds(ids: List<String>): List<Post> = ids.mapNotNull { id -> posts.firstOrNull { it.id == id } }

    override suspend fun subscriptions(): List<Subreddit> = subscriptions

    override suspend fun blockedUsers(): List<BlockedUser> = blockedUsers

    override suspend fun vote(target: ContentRef, direction: VoteDirection) = write { votes += target to direction }

    override suspend fun setSaved(target: ContentRef, saved: Boolean) = write { saves += target to saved }

    override suspend fun setBlocked(username: String, blocked: Boolean) = write { blocks += username to blocked }

    override suspend fun setNsfw(target: ContentRef.Post, nsfw: Boolean) = write { nsfwMarks += target to nsfw }

    override suspend fun delete(target: ContentRef) = write { deleted += target }

    private fun write(record: () -> Unit) {
        writeFailure?.let { throw it }
        record()
    }

    override fun userWebUrl(username: String): String = unanswered("userWebUrl")
    override suspend fun resolveShareLink(url: String): String = unanswered("resolveShareLink")
    override suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode> = unanswered("moreComments")
    override suspend fun report(target: ContentRef, reason: String) = unanswered("report")
    override suspend fun setHidden(target: ContentRef.Post, hidden: Boolean) = unanswered("setHidden")
    override suspend fun user(username: String): UserProfile = unanswered("user")
    override suspend fun userListing(username: String, section: ProfileSection, sort: ProfileSort, time: TimeRange?, after: String?): Page<ProfileItem> =
        unanswered("userListing")
    override suspend fun setFollowing(username: String, following: Boolean) = unanswered("setFollowing")
    override suspend fun setFriend(username: String, friend: Boolean) = unanswered("setFriend")
    override suspend fun friends(): List<Friend> = unanswered("friends")
    override suspend fun searchCommunities(query: String): List<Subreddit> = unanswered("searchCommunities")
    override suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment = unanswered("reply")
    override suspend fun editText(target: ContentRef, markdown: String): String = unanswered("editText")
    override suspend fun submitPost(submission: PostSubmission): String = unanswered("submitPost")

    private fun unanswered(operation: String): Nothing = error("InMemoryContentRepository has no answer for $operation yet; add one")
}
