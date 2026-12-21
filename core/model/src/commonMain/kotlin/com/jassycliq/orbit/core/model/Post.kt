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
    /** Where the post lives on the web: a reddit.com path (`/r/…/comments/…`) or a full URL (Lemmy). */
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

    /** [permalink] as a full URL, for Open in browser and Share. */
    val webUrl: String get() = webUrlOf(permalink)
}

/** A full URL for a source's permalink: Reddit's are site-relative paths, other sources give full URLs. */
fun webUrlOf(permalink: String): String =
    if (permalink.startsWith("http://") || permalink.startsWith("https://")) permalink else "https://www.reddit.com$permalink"
