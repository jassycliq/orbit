package com.jassycliq.orbit.core.model

/** A link or text post, mapped out of its data source's own format. */
data class Post(
    val id: String,
    val title: String,
    val author: String,
    val subreddit: String,
    val score: Int,
    val commentCount: Int,
    val createdUtcSeconds: Long,
    val permalink: String,
    val url: String,
    val domain: String,
    val selfText: String,
    val isSelf: Boolean,
    val isNsfw: Boolean,
    val isSpoiler: Boolean,
    val isStickied: Boolean,
    val flair: String?,
    val vote: VoteDirection,
    val isSaved: Boolean,
    val thumbnailUrl: String?,
    val media: Media,
) {
    val ref: ContentRef.Post get() = ContentRef.Post(id)
}
