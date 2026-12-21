package com.jassycliq.orbit.core.coil.media3

import android.graphics.Bitmap
import coil3.request.Options
import coil3.size.Scale
import coil3.size.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class VideoStillFetcherTest {
    private fun options(size: Size, scale: Scale = Scale.FILL) = Options(RuntimeEnvironment.getApplication(), size = size, scale = scale)
    private val frame = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)

    @Test
    fun aFrameShrinksToWhatTheRequestDrawsAndKeepsItsShape() {
        frame.scaledDownFor(options(Size(540, 540))).let { assertEquals(960 to 540, it.width to it.height) }
        frame.scaledDownFor(options(Size(960, 960), Scale.FIT)).let { assertEquals(960 to 540, it.width to it.height) }
    }

    @Test
    fun aFrameNeverGrows() {
        assertSame(frame, frame.scaledDownFor(options(Size(4000, 4000))))
        assertSame(frame, frame.scaledDownFor(options(Size.ORIGINAL)))
    }

    @Test
    fun stillsOfDifferentMomentsAreCachedApart() {
        val options = options(Size.ORIGINAL)
        val start = VideoStillKeyer.key(VideoStill("https://example.com/a.mp4"), options)
        assertNotEquals(start, VideoStillKeyer.key(VideoStill("https://example.com/a.mp4", positionMs = 2_000), options))
        assertNotEquals(start, VideoStillKeyer.key(VideoStill("https://example.com/b.mp4"), options))
    }
}
