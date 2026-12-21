package com.jassycliq.orbit.core.mediacache

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Every media store at once, for Settings: how much the cache holds and clearing it. Pictures, GIFs and videos
 * from the feed, post pages and the viewer all live in these stores.
 */
@SingleIn(AppScope::class)
@Inject
class MediaCache(private val stores: Set<MediaStore>, private val dispatchers: OrbitDispatchers) {
    private val measured = MutableStateFlow<Long?>(null)

    /** Bytes on disk across every store as of the last [measure] (null before the first). */
    val usage: StateFlow<Long?> = measured.asStateFlow()

    suspend fun measure() {
        measured.value = withContext(dispatchers.io) { stores.sumOf { it.usedBytes() } }
    }

    /** Empties every store, then measures again so Settings shows the drop. */
    suspend fun clear() {
        withContext(dispatchers.io) { stores.forEach { it.clear() } }
        measure()
    }
}
