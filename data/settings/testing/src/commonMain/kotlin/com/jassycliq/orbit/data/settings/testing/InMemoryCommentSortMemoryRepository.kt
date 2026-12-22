package com.jassycliq.orbit.data.settings.testing

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.data.settings.CommentSortMemoryRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@Inject
@SingleIn(AppScope::class)
class InMemoryCommentSortMemoryRepository : CommentSortMemoryRepository {
    val subreddits = mutableMapOf<String, CommentSort>()
    val posts = mutableMapOf<String, CommentSort>()

    override suspend fun forSubreddit(name: String): CommentSort? = subreddits[name.lowercase()]

    override suspend fun forPost(postId: String): CommentSort? = posts[postId]

    override suspend fun rememberForSubreddit(name: String, sort: CommentSort) {
        subreddits[name.lowercase()] = sort
    }

    override suspend fun rememberForPost(postId: String, sort: CommentSort) {
        posts[postId] = sort
    }
}
