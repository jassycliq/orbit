package com.jassycliq.orbit.core.model

data class Subreddit(
    val name: String,
    val title: String,
    val subscribers: Long,
    val iconUrl: String?,
    val isNsfw: Boolean,
    val publicDescription: String,
)
