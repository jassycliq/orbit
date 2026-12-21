package com.jassycliq.orbit.core.mediacache

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.model.MediaCacheSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ImageDiskCacheTest {
    private val size = MutableStateFlow(MediaCacheSize.GB1)
    private val root = Files.createTempDirectory("media-cache").toOkioPath()

    /** The cache, with the budget and its resizes running inline on the test's scheduler. */
    private fun TestScope.imageCache(): ImageDiskCache {
        val dispatchers = OrbitDispatchers.single(UnconfinedTestDispatcher(testScheduler))
        val budget = MediaCacheBudget(object : MediaCacheSizeSource { override val size = this@ImageDiskCacheTest.size }, backgroundScope)
        return ImageDiskCache(budget, MediaCacheDirectory(root), dispatchers, backgroundScope)
    }

    private fun ImageDiskCache.put(key: String, bytes: Int) {
        val editor = openEditor(key)!!
        FileSystem.SYSTEM.write(editor.data) { write(ByteArray(bytes)) }
        FileSystem.SYSTEM.write(editor.metadata) { writeUtf8("meta") }
        editor.commit()
    }

    @Test
    fun imagesGetAQuarterOfTheSettingAndFollowChanges() = runTest(UnconfinedTestDispatcher()) {
        val images = imageCache()
        assertEquals(MediaCacheSize.GB1.limits.imageBytes, images.maxSize)
        images.put("a", 1_000)
        size.value = MediaCacheSize.GB4
        assertEquals(MediaCacheSize.GB4.limits.imageBytes, images.maxSize)
        // The resized cache reads the same folder, so what was cached is still there.
        assertTrue(images.openSnapshot("a")?.use { true } ?: false)
    }

    @Test
    fun clearEmptiesIt() = runTest(UnconfinedTestDispatcher()) {
        val images = imageCache()
        images.put("a", 1_000)
        assertTrue(images.usedBytes() > 0)
        images.clear()
        assertEquals(0L, images.usedBytes())
    }
}
