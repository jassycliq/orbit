package com.jassycliq.orbit.data.source.cache

import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.FlairTemplate
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.ContentRepository
import kotlin.time.Clock

/**
 * Whichever source the account is on, with everything it loads and everything the user does kept in [cache]. Reads
 * still go to the source every time; screens ask the cache themselves for what to show until the answer comes.
 */
internal class CachingContentRepository(
    private val source: ContentRepository,
    private val cache: AccountContentCache,
) : ContentRepository by source {
    override suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post> =
        if (after == null) {
            cache.load(CacheKey.Feed(community, sort, time)) { source.feed(community, sort, time, after = null) }
        } else {
            cache.loadPosts { source.feed(community, sort, time, after) }
        }

    override suspend fun searchPosts(query: String, community: String?, sort: SearchSort, time: TimeRange?, after: String?): Page<Post> =
        cache.loadPosts { source.searchPosts(query, community, sort, time, after) }

    override suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String?, context: Int): PostWithComments =
        cache.load(CacheKey.Thread(postId, sort, commentId, context)) { source.postWithComments(postId, sort, commentId, context) }

    override suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode> =
        source.moreComments(postId, more, sort).also { cache.apply(ContentEdit.expanded(CacheKey.Thread(postId, sort), more, it)) }

    override suspend fun user(username: String): UserProfile = cache.load(CacheKey.Profile(username)) { source.user(username) }

    override suspend fun userListing(
        username: String,
        section: ProfileSection,
        sort: ProfileSort,
        time: TimeRange?,
        after: String?,
    ): Page<ProfileItem> = when (after) {
        null -> cache.load(CacheKey.ProfileList(username, section, sort, time)) { source.userListing(username, section, sort, time, after = null) }
        else -> source.userListing(username, section, sort, time, after)
    }

    override suspend fun vote(target: ContentRef, direction: VoteDirection) =
        cache.optimistic(ContentEdit.vote(target, direction)) { source.vote(target, direction) }

    override suspend fun setSaved(target: ContentRef, saved: Boolean) =
        cache.optimistic(ContentEdit.saved(target, saved)) { source.setSaved(target, saved) }

    override suspend fun delete(target: ContentRef) = cache.optimistic(ContentEdit.deleted(target)) { source.delete(target) }

    override suspend fun setHidden(target: ContentRef.Post, hidden: Boolean) =
        if (hidden) cache.optimistic(ContentEdit.hidden(setOf(target))) { source.setHidden(target, hidden = true) } else source.setHidden(target, hidden = false)

    override suspend fun hideAll(targets: List<ContentRef.Post>) =
        cache.optimistic(ContentEdit.hidden(targets.toSet())) { source.hideAll(targets) }

    override suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment =
        source.reply(parent, markdown).also { cache.apply(ContentEdit.replied(parent, it)) }

    override suspend fun editText(target: ContentRef, markdown: String): String =
        source.editText(target, markdown).also { cache.apply(ContentEdit.text(target, it, Clock.System.now().epochSeconds)) }

    override suspend fun setNsfw(target: ContentRef.Post, nsfw: Boolean) =
        cache.optimistic(ContentEdit.post(target) { it.copy(isNsfw = nsfw) }) { source.setNsfw(target, nsfw) }

    override suspend fun setSpoiler(target: ContentRef.Post, spoiler: Boolean) =
        cache.optimistic(ContentEdit.post(target) { it.copy(isSpoiler = spoiler) }) { source.setSpoiler(target, spoiler) }

    override suspend fun setPostFlair(target: ContentRef.Post, community: String, template: FlairTemplate) =
        cache.optimistic(ContentEdit.post(target) { it.copy(flair = template.text) }) { source.setPostFlair(target, community, template) }

    // The profile's header shows these; it loads them again next time.
    override suspend fun setFollowing(username: String, following: Boolean) =
        source.setFollowing(username, following).also { cache.drop(CacheKey.Profile(username)) }

    override suspend fun setFriend(username: String, friend: Boolean) =
        source.setFriend(username, friend).also { cache.drop(CacheKey.Profile(username)) }

    override suspend fun setBlocked(username: String, blocked: Boolean) =
        source.setBlocked(username, blocked).also { cache.drop(CacheKey.Profile(username)) }
}
