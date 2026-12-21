package com.jassycliq.orbit.core.media

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.mediacache.MediaCacheBudget
import com.jassycliq.orbit.core.mediacache.MediaCacheSizeSource
import com.jassycliq.orbit.core.model.MediaCacheSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** A video cache on the Robolectric app's cache folder, following [size] (default 1 GB). */
internal fun testVideoCache(size: MutableStateFlow<MediaCacheSize> = MutableStateFlow(MediaCacheSize.Default)): VideoCache {
    val dispatchers = OrbitDispatchers.single(Dispatchers.Unconfined) // coroutines-ok: test runs the budget inline
    val scope = CoroutineScope(Dispatchers.Unconfined) // coroutines-ok: test scope for the app-scoped budget
    val source = object : MediaCacheSizeSource {
        override val size = size
    }
    return VideoCache(RuntimeEnvironment.getApplication(), MediaCacheBudget(source, scope), dispatchers, scope)
}

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class VideoCacheTest {
    private val mb = 1024L * 1024L

    private fun VideoCache.put(key: String, bytes: Long) {
        val hole = cache.startReadWriteNonBlocking(key, 0, bytes)!!
        val file = cache.startFile(key, 0, bytes)
        file.writeBytes(ByteArray(bytes.toInt()))
        cache.commitFile(file, bytes)
        cache.releaseHoleSpan(hole)
    }

    @Test
    fun aSmallerSettingTrimsTheOldestVideosAtOnce() {
        val size = MutableStateFlow(MediaCacheSize.GB1)
        val videos = testVideoCache(size)
        videos.put("old", 150 * mb)
        videos.put("new", 150 * mb)
        assertEquals(300 * mb, videos.usedBytes())
        // 256 MB leaves 192 MB for video: the least recently used one goes.
        size.value = MediaCacheSize.MB256
        assertEquals(150 * mb, videos.usedBytes())
        assertEquals(setOf("new"), videos.cache.keys)
        videos.cache.release()
    }

    @Test
    fun clearEmptiesTheCache() {
        val videos = testVideoCache()
        videos.put("a", 2 * mb)
        videos.put("b", 3 * mb)
        videos.clear()
        assertEquals(0L, videos.usedBytes())
        assertTrue(videos.cache.keys.isEmpty())
        videos.cache.release()
    }
}
