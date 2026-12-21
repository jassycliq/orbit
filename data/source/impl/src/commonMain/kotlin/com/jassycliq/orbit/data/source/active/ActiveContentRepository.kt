package com.jassycliq.orbit.data.source.active

import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.SourceStatus
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.source.ContentRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.StateFlow

/** The [ContentRepository] features get: every call goes to the source picked in settings. */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class ActiveContentRepository(
    private val sources: Map<SourceKind, ContentRepository>,
    private val active: ActiveSource,
) : ContentRepository {

    private suspend fun source(): ContentRepository = sources.pick(active.current())

    private val default get() = sources.pick(SourceKind.Reddit)

    override val status: StateFlow<SourceStatus> = active.follow(sources, default.status.value) { it.status }

    override val capabilities: StateFlow<SourceCapabilities> =
        active.follow(sources, default.capabilities.value) { it.capabilities }

    override suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post> =
        source().feed(community, sort, time, after)

    override suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String?, context: Int): PostWithComments =
        source().postWithComments(postId, sort, commentId, context)

    // Links are routed while a tap is handled, so this reads the source the status already follows.
    private val now: ContentRepository get() = sources.pick(status.value.kind)

    override fun route(url: String): LinkTarget = now.route(url)

    override fun userWebUrl(username: String): String = now.userWebUrl(username)

    override suspend fun resolveShareLink(url: String): String = source().resolveShareLink(url)

    override suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode> =
        source().moreComments(postId, more, sort)

    override suspend fun vote(target: ContentRef, direction: VoteDirection) = source().vote(target, direction)

    override suspend fun setSaved(target: ContentRef, saved: Boolean) = source().setSaved(target, saved)

    override suspend fun setHidden(target: ContentRef.Post, hidden: Boolean) = source().setHidden(target, hidden)

    override suspend fun hideAll(targets: List<ContentRef.Post>) = source().hideAll(targets)

    override suspend fun user(username: String): UserProfile = source().user(username)

    override suspend fun userListing(
        username: String,
        section: ProfileSection,
        sort: ProfileSort,
        time: TimeRange?,
        after: String?,
    ): Page<ProfileItem> = source().userListing(username, section, sort, time, after)

    override suspend fun postsByIds(ids: List<String>): List<Post> = source().postsByIds(ids)

    override suspend fun setFollowing(username: String, following: Boolean) = source().setFollowing(username, following)

    override suspend fun setFriend(username: String, friend: Boolean) = source().setFriend(username, friend)

    override suspend fun setBlocked(username: String, blocked: Boolean) = source().setBlocked(username, blocked)

    override suspend fun friends(): List<Friend> = source().friends()

    override suspend fun searchCommunities(query: String): List<Subreddit> = source().searchCommunities(query)

    override suspend fun subscriptions(): List<Subreddit> = source().subscriptions()

    override suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment = source().reply(parent, markdown)

    override suspend fun editText(target: ContentRef, markdown: String): String = source().editText(target, markdown)

    override suspend fun delete(target: ContentRef) = source().delete(target)

    override suspend fun submitPost(submission: PostSubmission): String = source().submitPost(submission)
}
