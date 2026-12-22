package com.jassycliq.orbit.core.model

import kotlinx.serialization.Serializable

/** One node of a comment tree: a real comment, or a "load more" stub. */
@Serializable
sealed interface CommentNode {
    val id: String
    val depth: Int

    @Serializable
    data class Comment(
        override val id: String,
        override val depth: Int,
        val author: String,
        val body: String,
        val score: Int,
        val createdUtcSeconds: Long,
        val isSubmitter: Boolean,
        val isStickied: Boolean,
        val vote: VoteDirection,
        val isSaved: Boolean,
        val flair: String?,
        val replies: List<CommentNode>,
        /**
         * Where the comment lives on the web, like [Post.permalink]: a reddit.com path or a full URL. Empty for
         * a reply Orbit inserted itself before the source sent it back.
         */
        val permalink: String = "",
        /** You blocked the author; their comments start collapsed (Apollo's Blocked Users "Collapse"). */
        val authorBlocked: Boolean = false,
        /** When the comment was last edited (epoch seconds), or null if never; shown as the edited pencil. */
        val editedUtcSeconds: Long? = null,
    ) : CommentNode {
        val ref: ContentRef.Comment get() = ContentRef.Comment(id)

        /** [permalink] as a full URL, for Share; null when there is none. */
        val webUrl: String? get() = permalink.takeIf { it.isNotBlank() }?.let(::webUrlOf)
    }

    @Serializable
    data class More(
        override val id: String,
        override val depth: Int,
        val parentId: String,
        val count: Int,
        val childIds: List<String>,
    ) : CommentNode
}
