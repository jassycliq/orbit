package com.jassycliq.orbit.core.model

/** A new post to submit. Text posts use [body] (may be empty); link posts use [url]. */
data class PostSubmission(
    val subreddit: String,
    val title: String,
    val kind: PostKind,
    val body: String = "",
    val url: String = "",
    val isNsfw: Boolean = false,
    val isSpoiler: Boolean = false,
) {
    /** Why this can't be submitted yet, or null when it's ready. */
    val problem: String?
        get() = when {
            subreddit.isBlank() -> "Choose a subreddit."
            title.isBlank() -> "Add a title."
            title.length > MAX_TITLE -> "Titles can be up to $MAX_TITLE characters."
            kind == PostKind.Link && !(url.startsWith("http://") || url.startsWith("https://")) -> "Add a link that starts with http:// or https://."
            else -> null
        }

    companion object {
        const val MAX_TITLE = 300

        /** Accepts "r/foo", "/r/foo" or "foo". */
        fun normalizeSubreddit(input: String): String = input.trim().removePrefix("/").removePrefix("r/").trim('/')
    }
}

enum class PostKind { Text, Link }
