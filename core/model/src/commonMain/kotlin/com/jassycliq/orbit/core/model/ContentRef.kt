package com.jassycliq.orbit.core.model

/**
 * Which post, comment or private message an action targets, independent of the data source. Each source
 * turns it into its own identifier (Reddit's `t3_`/`t1_`/`t4_` fullnames, Lemmy's numeric post, comment and
 * private message ids), so features never build or parse those themselves.
 */
sealed interface ContentRef {
    /** The item's id on its source, without any kind prefix. */
    val id: String

    /**
     * A stable string for this item, for on-device storage (saved categories) and list keys. The format is
     * Orbit's own and doesn't change with the source: `post:`, `comment:` or `message:` plus the id.
     */
    val key: String get() = "${prefix(this)}$id"

    data class Post(override val id: String) : ContentRef

    data class Comment(override val id: String) : ContentRef

    data class Message(override val id: String) : ContentRef

    companion object {
        private const val POST = "post:"
        private const val COMMENT = "comment:"
        private const val MESSAGE = "message:"

        private fun prefix(ref: ContentRef) = when (ref) {
            is Post -> POST
            is Comment -> COMMENT
            is Message -> MESSAGE
        }

        /** Reads a [key] back; null when it isn't one. */
        fun parse(key: String): ContentRef? = when {
            key.startsWith(POST) -> Post(key.removePrefix(POST))
            key.startsWith(COMMENT) -> Comment(key.removePrefix(COMMENT))
            key.startsWith(MESSAGE) -> Message(key.removePrefix(MESSAGE))
            else -> null
        }?.takeIf { it.id.isNotEmpty() }
    }
}
