package com.jassycliq.orbit.core.model

/** One page of a Reddit listing. [after] is the cursor for the next page (null at the end). */
data class Page<T>(val items: List<T>, val after: String?)

data class PostWithComments(val post: Post, val comments: List<CommentNode>)
