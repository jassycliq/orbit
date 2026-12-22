package com.jassycliq.orbit.core.model

import kotlinx.serialization.Serializable

/** One page of a listing. [after] is the source's opaque cursor for the next page (null at the end). */
@Serializable
data class Page<T>(val items: List<T>, val after: String?)

/**
 * A post and its comments. When loaded for a single comment's context, [hasMoreParents] says the top
 * comment returned isn't top-level, so there are parents above it to load.
 */
@Serializable
data class PostWithComments(
    val post: Post,
    val comments: List<CommentNode>,
    val hasMoreParents: Boolean = false,
    /** The community's suggested comment sort for this post (Reddit's `suggested_sort`), when it sets one. */
    val suggestedSort: CommentSort? = null,
)
