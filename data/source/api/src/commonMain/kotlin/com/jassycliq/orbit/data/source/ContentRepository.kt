package com.jassycliq.orbit.data.source

import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.CommunityRule
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.LinkRouter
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
import com.jassycliq.orbit.core.model.SourceStatus
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import kotlinx.coroutines.flow.StateFlow

/**
 * Read and write operations on the active data source (Reddit today; Lemmy or others behind the same
 * interface). Features depend on this, never on a source's implementation. A source that isn't set up
 * ([status] is NotConfigured) throws [com.jassycliq.orbit.core.model.ApiKeyMissingException]. Reads work signed out where the
 * source allows; writes throw [NotSignedInException] unless a user is signed in. Ask [capabilities] before
 * offering something a source may not have: calling an unsupported operation throws
 * [UnsupportedBySourceException].
 */
interface ContentRepository {
    /** Which source this is and whether it is set up (for a generic "missing key" state). */
    val status: StateFlow<SourceStatus>

    /** What the source supports right now; it can change, e.g. when a source turns read-only. */
    val capabilities: StateFlow<SourceCapabilities>

    /** [community] null = the front page (subscriptions when signed in, popular otherwise). */
    suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post>

    /**
     * The post and its comments. With [commentId], only that comment's thread: its replies plus up to
     * [context] parents above it, for permalinks and inbox replies.
     */
    suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String? = null, context: Int = 0): PostWithComments

    /**
     * Keeps [post] as the list being tapped shows it, so its page can draw its header at once ([heldPost]) while
     * [postWithComments] loads. Only the last one is kept, and only for the account in use.
     */
    fun holdPost(post: Post) = Unit

    /** The post last given to [holdPost], if that was [postId]. */
    fun heldPost(postId: String): Post? = null

    /**
     * Where a tapped or deep-linked [url] goes, as this source reads links: its own posts, communities and
     * users open in Orbit, media opens in the viewer, and the rest goes to the browser. The default is
     * Reddit's link shapes ([LinkRouter]); other sources send Reddit links to the browser, since Reddit's ids
     * mean nothing to them.
     */
    fun route(url: String): LinkTarget = LinkRouter.route(url)

    /** [username]'s profile on the web, for Share and Open in browser. */
    fun userWebUrl(username: String): String

    /** Community [name]'s page on the web, for the feed's Share. */
    fun communityWebUrl(name: String): String = "https://www.reddit.com/r/$name"

    /**
     * Looks up a link [route] returned as [LinkTarget.ShareLink] (a redirect, or another server's copy of a
     * post) and returns the URL it leads to, which [route] can then place. Throws when it leads nowhere.
     * Only sources with [com.jassycliq.orbit.core.model.SourceFeature.ShareLinks].
     */
    suspend fun resolveShareLink(url: String): String

    /**
     * The post and its [limit] newest top-level comments, for the Live sort's polling. The default loads the
     * whole thread sorted by New; a source with a cheaper call overrides it.
     */
    suspend fun newestComments(postId: String, limit: Int): PostWithComments =
        postWithComments(postId, CommentSort.New).let { it.copy(comments = it.comments.take(limit)) }

    /** Expands a "load more comments" stub into its comments (re-nested under their parents). */
    suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode>

    suspend fun vote(target: ContentRef, direction: VoteDirection)

    suspend fun setSaved(target: ContentRef, saved: Boolean)

    /**
     * Reports a post or comment to its community's moderators with a free-text [reason]. Only sources with
     * [com.jassycliq.orbit.core.model.SourceFeature.Report].
     */
    suspend fun report(target: ContentRef, reason: String)

    /** Hides a post from listings (on the source, so it syncs), or unhides it. */
    suspend fun setHidden(target: ContentRef.Post, hidden: Boolean)

    /** Hides several posts at once. Sources that can batch override this. */
    suspend fun hideAll(targets: List<ContentRef.Post>) {
        targets.forEach { setHidden(it, hidden = true) }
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

    /** Posts by id, in the order given; ids the source no longer has are skipped. */
    suspend fun postsByIds(ids: List<String>): List<Post>

    /** Follows or unfollows [username]. */
    suspend fun setFollowing(username: String, following: Boolean)

    suspend fun setFriend(username: String, friend: Boolean)

    /** Blocks or unblocks [username]. */
    suspend fun setBlocked(username: String, blocked: Boolean)

    /**
     * The users you blocked, A-Z. Needs [com.jassycliq.orbit.core.model.SourceCapabilities.hasBlockedUsersList];
     * unblock with [setBlocked].
     */
    suspend fun blockedUsers(): List<BlockedUser> = throw UnsupportedBySourceException("Blocked users list")

    /** Your friends list, A-Z. */
    suspend fun friends(): List<Friend>

    suspend fun searchCommunities(query: String): List<Subreddit>

    /**
     * One page of posts matching [query], across the source ([community] null) or inside one community.
     * [time] applies to [SearchSort.supportsTimeRange] sorts. Needs
     * [com.jassycliq.orbit.core.model.SourceCapabilities.canSearchPosts].
     */
    suspend fun searchPosts(query: String, community: String?, sort: SearchSort, time: TimeRange?, after: String?): Page<Post> =
        throw UnsupportedBySourceException("Post search")

    /** Users whose names match [query]. Needs [com.jassycliq.orbit.core.model.SourceCapabilities.canSearchUsers]. */
    suspend fun searchUsers(query: String): List<UserProfile> = throw UnsupportedBySourceException("User search")

    /**
     * A short list of communities that are busy right now, for the Search tab. Needs
     * [com.jassycliq.orbit.core.model.SourceCapabilities.hasTrendingCommunities].
     */
    suspend fun trendingCommunities(): List<Subreddit> = throw UnsupportedBySourceException("Trending communities")

    /** The signed-in user's subscribed communities, A-Z (empty signed out). */
    suspend fun subscriptions(): List<Subreddit>

    // Communities: the subreddit list, Jump Bar, feed header and the community ••• menu. Each is gated by a
    // SourceCapabilities flag; a source without it keeps the default, which throws.

    /** [name]'s about page. Needs [com.jassycliq.orbit.core.model.SourceCapabilities.hasCommunityInfo]. */
    suspend fun community(name: String): CommunityInfo = throw UnsupportedBySourceException("Community info")

    /** [name]'s rules, in order. Needs [com.jassycliq.orbit.core.model.SourceCapabilities.hasCommunityRules]. */
    suspend fun communityRules(name: String): List<CommunityRule> = throw UnsupportedBySourceException("Community rules")

    /** [name]'s moderators' usernames. Needs [com.jassycliq.orbit.core.model.SourceCapabilities.hasModerators]. */
    suspend fun communityModerators(name: String): List<String> = throw UnsupportedBySourceException("Moderator lists")

    /** Subscribes to or unsubscribes from [name]. Needs [com.jassycliq.orbit.core.model.SourceCapabilities.canSubscribe]. */
    suspend fun setSubscribed(name: String, subscribed: Boolean): Unit = throw UnsupportedBySourceException("Subscribing")

    /**
     * Whether the signed-in account asks for NSFW media to be blurred (Reddit's "no thumbnails or previews for
     * NSFW", Lemmy's "Blur NSFW"); null when signed out or the source doesn't say, so the app's own setting applies.
     */
    suspend fun accountBlursNsfw(): Boolean? = null

    /** Your multireddits, A-Z. Needs [com.jassycliq.orbit.core.model.SourceCapabilities.hasMultireddits]. */
    suspend fun multireddits(): List<Multireddit> = throw UnsupportedBySourceException("Multireddits")

    /** Adds [community] to [multireddit] and returns the updated multireddit. */
    suspend fun addToMultireddit(multireddit: Multireddit, community: String): Multireddit =
        throw UnsupportedBySourceException("Multireddits")

    suspend fun deleteMultireddit(multireddit: Multireddit): Unit = throw UnsupportedBySourceException("Multireddits")

    /** Marks your own post NSFW or not. Needs [com.jassycliq.orbit.core.model.SourceCapabilities.canMarkNsfw]. */
    suspend fun setNsfw(target: ContentRef.Post, nsfw: Boolean): Unit = throw UnsupportedBySourceException("Marking NSFW")

    /** Marks your own post as a spoiler or not. Needs [com.jassycliq.orbit.core.model.SourceCapabilities.canMarkSpoiler]. */
    suspend fun setSpoiler(target: ContentRef.Post, spoiler: Boolean): Unit = throw UnsupportedBySourceException("Marking spoilers")

    /**
     * [community]'s flair templates you can pick: link flair for posts, or user flair when [forUser]. Needs
     * [com.jassycliq.orbit.core.model.SourceCapabilities.canSetPostFlair] / `canSetUserFlair`.
     */
    suspend fun flairTemplates(community: String, forUser: Boolean): List<FlairTemplate> = throw UnsupportedBySourceException("Flair")

    /** Sets your own post's flair to [template]. */
    suspend fun setPostFlair(target: ContentRef.Post, community: String, template: FlairTemplate): Unit = throw UnsupportedBySourceException("Flair")

    /** Sets [username]'s (your own) user flair in [community] to [template]. */
    suspend fun setUserFlair(community: String, username: String, template: FlairTemplate): Unit = throw UnsupportedBySourceException("Flair")

    /**
     * The communities the signed-in account moderates, A-Z; empty when signed out. Needs
     * [com.jassycliq.orbit.core.model.SourceCapabilities.hasModeratedCommunities].
     */
    suspend fun moderatedCommunities(): List<Subreddit> = throw UnsupportedBySourceException("Moderated communities")

    /** Posts a comment under [parent] (a post or a comment) and returns it as the source stored it. */
    suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment

    /** Edits the text of your own comment or text post; returns the stored markdown. */
    suspend fun editText(target: ContentRef, markdown: String): String

    /** Deletes your own comment or post. */
    suspend fun delete(target: ContentRef)

    /** Submits a new post and returns its id. */
    suspend fun submitPost(submission: PostSubmission): String
}

/** A write was attempted while signed out. */
class NotSignedInException : IllegalStateException("Sign in to do that.")

/** The active source doesn't offer this operation; check [ContentRepository.capabilities] first. */
class UnsupportedBySourceException(operation: String) : UnsupportedOperationException("$operation isn't available on this source.")
