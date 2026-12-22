package com.jassycliq.orbit.core.model

import kotlinx.serialization.Serializable

/** A user's profile, mapped out of its data source. Sources without karma report 0 (see [SourceFeature.Karma]). */
@Serializable
data class UserProfile(
    val name: String,
    val postKarma: Int,
    val commentKarma: Int,
    val createdUtcSeconds: Long,
    val iconUrl: String?,
    val description: String,
    val isFriend: Boolean,
    val isSuspended: Boolean,
    /** You follow this user (subscribed to their `u_` profile subreddit). */
    val isFollowing: Boolean = false,
    /** You blocked this user. */
    val isBlocked: Boolean = false,
) {
    val totalKarma: Int get() = postKarma + commentKarma
}

/** A comment as listed on a user's profile: it carries the post it belongs to instead of replies. */
@Serializable
data class UserComment(
    val id: String,
    val author: String,
    val body: String,
    val score: Int,
    val createdUtcSeconds: Long,
    val subreddit: String,
    /** The parent post's id. */
    val postId: String,
    val postTitle: String,
    val permalink: String,
    val vote: VoteDirection,
    val isSaved: Boolean,
) {
    val ref: ContentRef.Comment get() = ContentRef.Comment(id)
}

/** One row of a profile listing: Overview and Saved mix posts and comments. */
@Serializable
sealed interface ProfileItem {
    val id: String
    val ref: ContentRef
    val vote: VoteDirection
    val isSaved: Boolean

    /** A copy with [direction] applied, adjusting the score the way Reddit will. */
    fun withVote(direction: VoteDirection): ProfileItem

    fun withSaved(saved: Boolean): ProfileItem

    @Serializable
    data class PostItem(val post: Post, val isHidden: Boolean = false) : ProfileItem {
        override val id: String get() = post.id
        override val ref: ContentRef get() = post.ref
        override val vote: VoteDirection get() = post.vote
        override val isSaved: Boolean get() = post.isSaved

        override fun withVote(direction: VoteDirection) =
            copy(post = post.copy(vote = direction, score = post.score + post.vote.scoreDeltaTo(direction)))

        override fun withSaved(saved: Boolean) = copy(post = post.copy(isSaved = saved))
    }

    @Serializable
    data class CommentItem(val comment: UserComment) : ProfileItem {
        override val id: String get() = comment.id
        override val ref: ContentRef get() = comment.ref
        override val vote: VoteDirection get() = comment.vote
        override val isSaved: Boolean get() = comment.isSaved

        override fun withVote(direction: VoteDirection) =
            copy(comment = comment.copy(vote = direction, score = comment.score + comment.vote.scoreDeltaTo(direction)))

        override fun withSaved(saved: Boolean) = copy(comment = comment.copy(isSaved = saved))
    }
}

/**
 * The lists on a profile page. [selfOnly] lists are private to the signed-in user. [Friends] and
 * [RecentlyRead] aren't user listings: friends come from the source's friends list and recently read posts
 * from the on-device read history (see [isUserListing]). A source lists the ones it has in
 * [SourceCapabilities.profileSections].
 */
enum class ProfileSection(val selfOnly: Boolean, val sortable: Boolean) {
    Overview(selfOnly = false, sortable = true),
    Posts(selfOnly = false, sortable = true),
    Comments(selfOnly = false, sortable = true),
    Saved(selfOnly = true, sortable = false),
    Upvoted(selfOnly = true, sortable = false),
    Hidden(selfOnly = true, sortable = false),
    Friends(selfOnly = true, sortable = false),
    RecentlyRead(selfOnly = true, sortable = false),
    ;

    /** True for sections the source lists per user (everything but [Friends] and [RecentlyRead]). */
    val isUserListing: Boolean get() = this != Friends && this != RecentlyRead

    companion object {
        /** The sections shown for [isSelf] (your own profile adds Saved, Upvoted and Hidden). */
        fun visibleFor(isSelf: Boolean, available: Collection<ProfileSection> = entries): List<ProfileSection> =
            entries.filter { (isSelf || !it.selfOnly) && it in available }
    }
}

/** Sorts for user listings; a source lists the ones it offers in [SourceCapabilities.profileSorts]. */
enum class ProfileSort(val supportsTimeRange: Boolean) {
    New(supportsTimeRange = false),
    Hot(supportsTimeRange = false),
    Top(supportsTimeRange = true),
    Controversial(supportsTimeRange = true),
}
