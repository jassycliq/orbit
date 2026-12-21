package com.jassycliq.orbit.core.model

internal fun feedPost(
    id: String,
    title: String = "Post $id",
    subreddit: String = "pics",
    url: String = "https://example.com/$id",
    domain: String = "example.com",
    flair: String? = null,
    stickied: Boolean = false,
) = Post(
    id = id, title = title, author = "someone", subreddit = subreddit, score = 1, commentCount = 0,
    createdUtcSeconds = 0, permalink = "/r/$subreddit/comments/$id/", url = url, domain = domain, selfText = "",
    isSelf = false, isNsfw = false, isSpoiler = false, isStickied = stickied, flair = flair,
    vote = VoteDirection.None, isSaved = false, thumbnailUrl = null, media = Media.None,
)
