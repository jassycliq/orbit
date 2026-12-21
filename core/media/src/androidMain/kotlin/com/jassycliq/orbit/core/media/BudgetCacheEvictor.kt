package com.jassycliq.orbit.core.media

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheEvictor
import androidx.media3.datasource.cache.CacheSpan
import java.util.TreeSet

/**
 * Media3's least-recently-used eviction with a limit read live from [maxBytes], so changing the media cache size
 * applies without a restart (Media3's own LeastRecentlyUsedCacheEvictor fixes its limit at construction). The
 * cache calls these methods while holding its own lock; [trim] takes the same lock.
 */
@OptIn(UnstableApi::class)
internal class BudgetCacheEvictor(private val maxBytes: () -> Long) : CacheEvictor {
    private val spans = TreeSet<CacheSpan>(compareBy<CacheSpan> { it.lastTouchTimestamp }.thenBy { it })
    private var currentSize = 0L

    /** Evicts down to the current limit now, after the limit shrank. */
    fun trim(cache: Cache) {
        synchronized(cache) { evict(cache, 0) }
    }

    override fun requiresCacheSpanTouches(): Boolean = true

    override fun onCacheInitialized() = Unit

    override fun onStartFile(cache: Cache, key: String, position: Long, length: Long) {
        if (length != C.LENGTH_UNSET.toLong()) evict(cache, length)
    }

    override fun onSpanAdded(cache: Cache, span: CacheSpan) {
        spans.add(span)
        currentSize += span.length
        evict(cache, 0)
    }

    override fun onSpanRemoved(cache: Cache, span: CacheSpan) {
        spans.remove(span)
        currentSize -= span.length
    }

    override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) {
        onSpanRemoved(cache, oldSpan)
        onSpanAdded(cache, newSpan)
    }

    private fun evict(cache: Cache, requiredSpace: Long) {
        val limit = maxBytes()
        while (currentSize + requiredSpace > limit && spans.isNotEmpty()) {
            cache.removeSpan(spans.first())
        }
    }
}
