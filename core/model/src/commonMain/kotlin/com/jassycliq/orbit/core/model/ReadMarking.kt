package com.jassycliq.orbit.core.model

/** Apollo's read-post rules for feeds: Mark Read on Scroll and Hide Read Posts. */
object ReadMarking {
    /**
     * Posts whose rows left the list through the top when the first visible row moved from [fromIndex] to
     * [toIndex]: everything in between, minus stickied posts and ones already read. Scrolling up marks nothing.
     */
    fun scrolledPast(posts: List<Post>, fromIndex: Int, toIndex: Int, readIds: Set<String>): List<Post> {
        if (toIndex <= fromIndex) return emptyList()
        val start = fromIndex.coerceAtLeast(0)
        val end = toIndex.coerceAtMost(posts.size)
        if (start >= end) return emptyList()
        return posts.subList(start, end).filter { !it.isStickied && it.id !in readIds }
    }

    /** The read posts in [posts]; stickied posts stay, so a subreddit's pinned posts don't vanish. */
    fun readPosts(posts: List<Post>, readIds: Set<String>): List<Post> =
        posts.filter { it.id in readIds && !it.isStickied }

    /** "Hide Posts Above": every post before [post], stickied ones included. */
    fun postsAbove(posts: List<Post>, post: Post): List<Post> {
        val index = posts.indexOfFirst { it.id == post.id }
        return if (index <= 0) emptyList() else posts.subList(0, index)
    }
}
