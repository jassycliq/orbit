package com.jassycliq.orbit.core.model

/** One of a subreddit's link flair templates (`/r/{sr}/api/link_flair_v2`). */
data class FlairTemplate(
    val id: String,
    val text: String,
    /** Mods can let posters rewrite the text of a template. */
    val isEditable: Boolean,
    /** `#rrggbb`, or null for Reddit's default chip color. */
    val backgroundColor: String?,
    val darkText: Boolean,
) {
    /** Parsed [backgroundColor] as 0xRRGGBB, or null when unset or malformed. */
    val backgroundRgb: Int?
        get() = backgroundColor?.removePrefix("#")?.takeIf { it.length == 6 }?.toIntOrNull(16)
}

/** The flair chosen for a new post: a template, with its text possibly edited. */
data class PostFlair(val templateId: String, val text: String)

/** What a subreddit allows when submitting, loaded once a subreddit is picked in the composer. */
data class SubmitOptions(
    val flairs: List<FlairTemplate>,
    val isFlairRequired: Boolean,
) {
    companion object {
        val None = SubmitOptions(emptyList(), isFlairRequired = false)
    }
}
