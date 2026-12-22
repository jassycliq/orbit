package com.jassycliq.orbit.core.media

import coil3.PlatformContext
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.size.Size
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.MediaStill
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class HostedCoversTest {
    private val asked = mutableListOf<HostedMedia>()
    private var cover: String? = "https://host/cat.jpg"
    private val covers = HostedCovers(
        object : HostedVideoLookup {
            override suspend fun videoOf(media: HostedMedia): VideoSource? = null
            override suspend fun coverOf(media: HostedMedia): String? = cover.also { asked += media }
        },
    )
    private val loaded = mutableListOf<Any>()
    private val cat = HostedMedia(MediaHost.RedGifs, "cat")

    /** Stands in for the rest of the image loader: notes what it was asked to load. */
    private inner class Chain(override val request: ImageRequest) : Interceptor.Chain {
        override val size: Size = Size.ORIGINAL
        override fun withRequest(request: ImageRequest) = Chain(request)
        override fun withSize(size: Size) = this
        override suspend fun proceed(): ImageResult {
            loaded += request.data
            return ErrorResult(null, request, IllegalStateException("not loading in a test"))
        }
    }

    private suspend fun load(data: Any) = covers.intercept(Chain(ImageRequest.Builder(PlatformContext.INSTANCE).data(data).build()))

    @Test
    fun aHostedCoverLoadsAsItsHostsPictureAndAtOnceTheSecondTime() = runTest {
        load(MediaStill.HostedCover(cat))
        assertEquals(AUTOPLAY_SETTLE_MS, currentTime)
        load(MediaStill.HostedCover(cat))
        assertEquals(AUTOPLAY_SETTLE_MS, currentTime)
        assertEquals(listOf<Any>("https://host/cat.jpg", "https://host/cat.jpg"), loaded)
    }

    @Test
    fun aRowFlungPastAsksTheHostNothing() = runTest {
        val row = launch { load(MediaStill.HostedCover(cat)) }
        advanceTimeBy(AUTOPLAY_SETTLE_MS / 2)
        row.cancel()
        row.join()
        assertTrue(asked.isEmpty())
    }

    @Test
    fun aHostWithNoCoverFailsAndOtherPicturesPassThrough() = runTest {
        cover = null
        assertIs<ErrorResult>(load(MediaStill.HostedCover(cat)))
        assertTrue(loaded.isEmpty())
        load("https://example.com/a.jpg")
        assertEquals(listOf<Any>("https://example.com/a.jpg"), loaded)
    }
}
