package com.jassycliq.orbit.core.mediacache

import coil3.disk.DiskCache
import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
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
import kotlin.concurrent.Volatile
import okio.FileSystem
import okio.Path

/**
 * The image loader's disk cache (pictures, GIFs, video poster frames), sized to the image share of
 * [MediaCacheBudget]. Coil's cache takes its limit once, when built, so a new size swaps in a fresh cache on the
 * same folder: it reads the old one's journal and trims to the new limit. A load that was writing to the old cache
 * at that moment just misses the cache and comes from the network.
 */
@SingleIn(AppScope::class)
@Inject
class ImageDiskCache(
    private val budget: MediaCacheBudget,
    private val root: MediaCacheDirectory,
    dispatchers: OrbitDispatchers,
    @AppCoroutineScope scope: CoroutineScope,
) : DiskCache, MediaStore {
    private val cleanup = dispatchers.io

    // Built on first use, which is the image loader's first disk read (off the main thread).
    @Volatile
    private var current: Lazy<DiskCache> = lazy(::build)

    init {
        // The old cache shuts down before the new one can open, so the folder never has two journal writers.
        scope.launch(dispatchers.io) {
            budget.limits.drop(1).collect {
                val old = current
                if (old.isInitialized()) {
                    old.value.shutdown()
                    current = lazy(::build)
                }
            }
        }
    }

    private fun build(): DiskCache = DiskCache.Builder()
        .directory(root.path / IMAGE_DIR)
        .maxSizeBytes(budget.limits.value.imageBytes)
        .cleanupDispatcher(cleanup)
        .build()

    private val cache: DiskCache get() = current.value

    override val size: Long get() = cache.size
    override val maxSize: Long get() = cache.maxSize
    override val directory get(): Path = cache.directory
    override val fileSystem: FileSystem get() = cache.fileSystem
    override fun openSnapshot(key: String): DiskCache.Snapshot? = cache.openSnapshot(key)
    override fun openEditor(key: String): DiskCache.Editor? = cache.openEditor(key)
    override fun remove(key: String): Boolean = cache.remove(key)
    override fun clear() = cache.clear()
    override fun shutdown() = cache.shutdown()

    override fun usedBytes(): Long = cache.size

    private companion object {
        const val IMAGE_DIR = "image_cache"
    }
}

/** Registers [ImageDiskCache] as one of the app's media stores, for Settings' size and Clear media cache. */
@ContributesTo(AppScope::class)
@BindingContainer
interface ImageDiskCacheBinding {
    @Binds
    @IntoSet
    val ImageDiskCache.store: MediaStore
}
