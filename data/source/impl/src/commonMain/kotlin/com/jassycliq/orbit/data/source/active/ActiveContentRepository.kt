package com.jassycliq.orbit.data.source.active

import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.CommunityRule
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.FlairTemplate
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
import com.jassycliq.orbit.data.source.session.SourceSessions
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.StateFlow

/** The [ContentRepository] features get: every call goes to the active account (see AccountSessionGraph). */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class ActiveContentRepository(private val sessions: SourceSessions) : ContentRepository {

    private suspend fun source(): ContentRepository = sessions.account().content

    override val status: StateFlow<SourceStatus> = sessions.followAccount(SourceStatus(SourceKind.Reddit, SourceSetup.Ready)) { it.content.status }

    override val capabilities: StateFlow<SourceCapabilities> =
        sessions.followAccount(SourceCapabilities.All) { it.content.capabilities }

    override suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post> =
        source().feed(community, sort, time, after)

    override suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String?, context: Int): PostWithComments =
        source().postWithComments(postId, sort, commentId, context)

    /** The post being opened and the account whose list it came from: its votes mean nothing to another one. */
    private var held: Pair<ContentRepository?, Post>? = null

    override fun holdPost(post: Post) {
        held = now to post
    }

    override fun heldPost(postId: String): Post? = held?.takeIf { (account, post) -> account === now && post.id == postId }?.second

    // Links are routed while a tap is handled, so these read the account the status already follows. Before
    // settings load there is none yet: links get the shared default routing, and no profile is on screen to share.
    private val now: ContentRepository? get() = sessions.accountNow()?.content

    override fun route(url: String): LinkTarget = now?.route(url) ?: super.route(url)

    override fun userWebUrl(username: String): String = now?.userWebUrl(username).orEmpty()

    override fun communityWebUrl(name: String): String = now?.communityWebUrl(name).orEmpty()

    override suspend fun resolveShareLink(url: String): String = source().resolveShareLink(url)

    override suspend fun newestComments(postId: String, limit: Int): PostWithComments = source().newestComments(postId, limit)

    override suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode> =
        source().moreComments(postId, more, sort)

    override suspend fun vote(target: ContentRef, direction: VoteDirection) = source().vote(target, direction)

    override suspend fun setSaved(target: ContentRef, saved: Boolean) = source().setSaved(target, saved)

    override suspend fun report(target: ContentRef, reason: String) = source().report(target, reason)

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

    override suspend fun blockedUsers(): List<BlockedUser> = source().blockedUsers()

    override suspend fun friends(): List<Friend> = source().friends()

    override suspend fun searchCommunities(query: String): List<Subreddit> = source().searchCommunities(query)

    override suspend fun searchPosts(query: String, community: String?, sort: SearchSort, time: TimeRange?, after: String?): Page<Post> =
        source().searchPosts(query, community, sort, time, after)

    override suspend fun searchUsers(query: String): List<UserProfile> = source().searchUsers(query)

    override suspend fun trendingCommunities(): List<Subreddit> = source().trendingCommunities()

    override suspend fun subscriptions(): List<Subreddit> = source().subscriptions()

    override suspend fun community(name: String): CommunityInfo = source().community(name)

    override suspend fun accountBlursNsfw(): Boolean? = source().accountBlursNsfw()

    override suspend fun communityRules(name: String): List<CommunityRule> = source().communityRules(name)

    override suspend fun communityModerators(name: String): List<String> = source().communityModerators(name)

    override suspend fun setSubscribed(name: String, subscribed: Boolean) = source().setSubscribed(name, subscribed)

    override suspend fun multireddits(): List<Multireddit> = source().multireddits()

    override suspend fun addToMultireddit(multireddit: Multireddit, community: String): Multireddit =
        source().addToMultireddit(multireddit, community)

    override suspend fun deleteMultireddit(multireddit: Multireddit) = source().deleteMultireddit(multireddit)

    override suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment = source().reply(parent, markdown)

    override suspend fun editText(target: ContentRef, markdown: String): String = source().editText(target, markdown)

    override suspend fun delete(target: ContentRef) = source().delete(target)

    override suspend fun setNsfw(target: ContentRef.Post, nsfw: Boolean) = source().setNsfw(target, nsfw)

    override suspend fun setSpoiler(target: ContentRef.Post, spoiler: Boolean) = source().setSpoiler(target, spoiler)

    override suspend fun moderatedCommunities(): List<Subreddit> = source().moderatedCommunities()

    override suspend fun flairTemplates(community: String, forUser: Boolean): List<FlairTemplate> = source().flairTemplates(community, forUser)

    override suspend fun setPostFlair(target: ContentRef.Post, community: String, template: FlairTemplate) =
        source().setPostFlair(target, community, template)

    override suspend fun setUserFlair(community: String, username: String, template: FlairTemplate) =
        source().setUserFlair(community, username, template)

    override suspend fun submitPost(submission: PostSubmission): String = source().submitPost(submission)
}
