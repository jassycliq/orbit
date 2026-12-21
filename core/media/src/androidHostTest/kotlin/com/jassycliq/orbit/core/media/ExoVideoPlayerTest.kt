package com.jassycliq.orbit.core.media

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
class ExoVideoPlayerTest {
    private val source = VideoSource(url = "https://example.com/clip.mp4", hlsUrl = null, isGif = false)
    private val engine = AndroidVideoEngine(RuntimeEnvironment.getApplication(), testVideoCache())

    // 0.1.15 crashed here: prepare() ran inside the `exo` initializer and synchronously told the listener the
    // state changed, whose refresh() read `exo` before it was assigned (NullPointerException in composition).
    @Test
    fun buildingAPlayerDoesNotTouchItBeforeItExists() {
        val player = engine.createPlayer(source, loop = true, muted = true, startPositionMs = 1_500)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1_500L, player.positionMs)
        player.release()
    }

    // Players and preloads share the engine's disk cache; starting and stopping a preload must not throw.
    @Test
    fun aPreloadCanStartAndStop() {
        val preload = engine.preload(VideoSource(url = "https://example.com/other.mp4"), startPositionMs = 0)
        shadowOf(Looper.getMainLooper()).idle()
        preload.cancel()
        shadowOf(Looper.getMainLooper()).idle()
    }
}
