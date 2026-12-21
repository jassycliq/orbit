package com.jassycliq.orbit.core.model

/** One node of a comment tree: a real comment, or a "load more" stub. */
sealed interface CommentNode {
    val id: String
    val depth: Int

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
    ) : CommentNode {
        val ref: ContentRef.Comment get() = ContentRef.Comment(id)
    }

    data class More(
        override val id: String,
        override val depth: Int,
        val parentId: String,
        val count: Int,
        val childIds: List<String>,
    ) : CommentNode
}
