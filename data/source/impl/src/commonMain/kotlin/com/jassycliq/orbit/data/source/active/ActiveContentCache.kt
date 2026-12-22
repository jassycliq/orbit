package com.jassycliq.orbit.data.source.active

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.CachedThread
import com.jassycliq.orbit.data.source.ContentCache
import com.jassycliq.orbit.data.source.session.SourceSessions
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

/** The [ContentCache] features get: the active account's. Before there is one, nothing is cached. */
@ContributesBinding(AppScope::class)
internal class ActiveContentCache(private val sessions: SourceSessions) : ContentCache {
    private val now: ContentCache? get() = sessions.accountNow()?.cache

    override fun <T : Any> peek(key: CacheKey<T>): T? = now?.peek(key)

    override suspend fun <T : Any> get(key: CacheKey<T>): T? = sessions.account().cache.get(key)

    override fun post(id: String): Post? = now?.post(id)

    override fun latestThread(postId: String, sort: CommentSort?, commentId: String?, context: Int): CachedThread? =
        now?.latestThread(postId, sort, commentId, context)
}
