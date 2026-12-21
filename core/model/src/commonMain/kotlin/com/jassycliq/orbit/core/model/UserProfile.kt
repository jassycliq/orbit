package com.jassycliq.orbit.core.model

/** A Reddit user's `about` data, mapped out of the API's `t2` thing. */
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
data class UserComment(
    val id: String,
    val author: String,
    val body: String,
    val score: Int,
    val createdUtcSeconds: Long,
    val subreddit: String,
    /** The parent post's id, without the `t3_` prefix. */
    val postId: String,
    val postTitle: String,
    val permalink: String,
    val vote: VoteDirection,
    val isSaved: Boolean,
) {
    val fullname: String get() = "t1_$id"
}

/** One row of a profile listing: Overview and Saved mix posts and comments. */
sealed interface ProfileItem {
    val id: String
    val fullname: String
    val vote: VoteDirection
    val isSaved: Boolean

    /** A copy with [direction] applied, adjusting the score the way Reddit will. */
    fun withVote(direction: VoteDirection): ProfileItem

    fun withSaved(saved: Boolean): ProfileItem

    data class PostItem(val post: Post, val isHidden: Boolean = false) : ProfileItem {
        override val id: String get() = post.id
        override val fullname: String get() = post.fullname
        override val vote: VoteDirection get() = post.vote
        override val isSaved: Boolean get() = post.isSaved

        override fun withVote(direction: VoteDirection) =
            copy(post = post.copy(vote = direction, score = post.score + post.vote.scoreDeltaTo(direction)))

        override fun withSaved(saved: Boolean) = copy(post = post.copy(isSaved = saved))
    }

    data class CommentItem(val comment: UserComment) : ProfileItem {
        override val id: String get() = comment.id
        override val fullname: String get() = comment.fullname
        override val vote: VoteDirection get() = comment.vote
        override val isSaved: Boolean get() = comment.isSaved

        override fun withVote(direction: VoteDirection) =
            copy(comment = comment.copy(vote = direction, score = comment.score + comment.vote.scoreDeltaTo(direction)))

        override fun withSaved(saved: Boolean) = copy(comment = comment.copy(isSaved = saved))
    }
}

/**
 * The lists on a profile page. [selfOnly] lists are private to the signed-in user (Reddit returns 403 otherwise).
 * [Friends] and [RecentlyRead] aren't user listings: friends come from `/api/v1/me/friends` and recently read
 * posts from the on-device read history (see [isUserListing]).
 */
enum class ProfileSection(val label: String, val path: String, val selfOnly: Boolean, val sortable: Boolean) {
    Overview("Overview", "overview", selfOnly = false, sortable = true),
    Posts("Posts", "submitted", selfOnly = false, sortable = true),
    Comments("Comments", "comments", selfOnly = false, sortable = true),
    Saved("Saved", "saved", selfOnly = true, sortable = false),
    Upvoted("Upvoted", "upvoted", selfOnly = true, sortable = false),
    Hidden("Hidden", "hidden", selfOnly = true, sortable = false),
    Friends("Friends", "friends", selfOnly = true, sortable = false),
    RecentlyRead("Recently Read", "recently_read", selfOnly = true, sortable = false),
    ;

    /** True for sections served by `/user/{name}/{path}`. */
    val isUserListing: Boolean get() = this != Friends && this != RecentlyRead

    companion object {
        /** The sections shown for [isSelf] (your own profile adds Saved, Upvoted and Hidden). */
        fun visibleFor(isSelf: Boolean): List<ProfileSection> = entries.filter { isSelf || !it.selfOnly }
    }
}

/** Sorts Reddit offers on user listings. */
enum class ProfileSort(val label: String, val apiValue: String, val supportsTimeRange: Boolean) {
    New("New", "new", supportsTimeRange = false),
    Hot("Hot", "hot", supportsTimeRange = false),
    Top("Top", "top", supportsTimeRange = true),
    Controversial("Controversial", "controversial", supportsTimeRange = true),
}
