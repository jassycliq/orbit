package com.jassycliq.orbit.core.media

import android.app.Application
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.SimpleCache
import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.mediacache.MediaCacheBudget
import com.jassycliq.orbit.core.mediacache.MediaStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.io.File

/**
 * The on-disk video cache players read through and preloads fill, sized to the video share of [MediaCacheBudget]
 * (three quarters of the media cache setting). Least recently used videos go first once it's full; a smaller
 * setting trims it at once. One cache per folder per process (SimpleCache locks its folder), so it lives here,
 * app-scoped, and opens on the first video the app shows.
 */
@OptIn(UnstableApi::class)
@SingleIn(AppScope::class)
@Inject
class VideoCache(
    private val context: Application,
    budget: MediaCacheBudget,
    dispatchers: OrbitDispatchers,
    @AppCoroutineScope scope: CoroutineScope,
) : MediaStore {
    private val evictor = BudgetCacheEvictor { budget.limits.value.videoBytes }

    private val lazyCache = lazy<Cache> { SimpleCache(File(context.cacheDir, CACHE_DIR), evictor, StandaloneDatabaseProvider(context)) }
    val cache: Cache by lazyCache

    init {
        scope.launch(dispatchers.io) {
            budget.limits.drop(1).collect { if (lazyCache.isInitialized()) evictor.trim(cache) }
        }
    }

    override fun usedBytes(): Long = cache.cacheSpace

    // Never delete the folder while the cache is open: remove each video through the cache instead. Players
    // reading one fall back to the network.
    override fun clear() {
        cache.keys.toList().forEach { cache.removeResource(it) }
    }

    private companion object {
        const val CACHE_DIR = "video"
    }
}

/** Registers [VideoCache] as one of the app's media stores, for Settings' size and Clear media cache. */
@ContributesTo(AppScope::class)
@BindingContainer
interface VideoCacheBinding {
    @Binds
    @IntoSet
    val VideoCache.store: MediaStore
}
