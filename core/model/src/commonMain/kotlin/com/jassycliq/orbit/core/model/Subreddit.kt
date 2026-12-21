package com.jassycliq.orbit.core.model

/** A community to browse and post in: a subreddit on Reddit, a community on Lemmy. */
data class Subreddit(
    val name: String,
    val title: String,
    val subscribers: Long,
    val iconUrl: String?,
    val isNsfw: Boolean,
    val publicDescription: String,
)
