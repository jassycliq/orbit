package com.jassycliq.orbit.data.source.testing

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.CachedThread
import com.jassycliq.orbit.data.source.ContentCache
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/** A cache that holds only what the test puts in it: loads don't fill it. */
@Inject
@SingleIn(AppScope::class)
class InMemoryContentCache : ContentCache {
    val posts = mutableMapOf<String, Post>()

    /** In memory, so [peek] and [latestThread] find it too. */
    private val entries = mutableMapOf<CacheKey<*>, Any>()

    /** Only on disk: [get] alone finds it. */
    private val stored = mutableMapOf<CacheKey<*>, Any>()

    fun <T : Any> put(key: CacheKey<T>, value: T) {
        entries[key] = value
    }

    fun <T : Any> putOnDisk(key: CacheKey<T>, value: T) {
        stored[key] = value
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> peek(key: CacheKey<T>): T? = entries[key] as T?

    @Suppress("UNCHECKED_CAST")
    override suspend fun <T : Any> get(key: CacheKey<T>): T? = peek(key) ?: stored[key] as T?

    override fun post(id: String): Post? = posts[id]

    override fun latestThread(postId: String, sort: CommentSort?, commentId: String?, context: Int): CachedThread? =
        entries.entries.lastOrNull { (key, _) ->
            key is CacheKey.Thread && key.postId == postId && key.commentId == commentId && key.context == context && (sort == null || key.sort == sort)
        }?.let { (key, value) -> CachedThread((key as CacheKey.Thread).sort, value as PostWithComments) }
}
