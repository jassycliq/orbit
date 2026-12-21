package com.jassycliq.orbit.core.media

import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
class ExoVideoPlayerTest {
    private val source = VideoSource(url = "https://example.com/clip.mp4", hlsUrl = null, isGif = false)
    private val sharedSurface = MutableStateFlow(false)
    private val engine = AndroidVideoEngine(RuntimeEnvironment.getApplication(), testVideoStreams(), testSharedSurface(sharedSurface))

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

    // Settings › Media › Shared video surface applies from the next player on, and those own a surface to give back.
    @Test
    fun aSharedSurfacePlayerPreparesAndReleases() {
        sharedSurface.value = true
        val player = engine.createPlayer(source, loop = true, muted = true, startPositionMs = 1_500)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1_500L, player.positionMs)
        assertNull(player.captureFrame())
        player.release()
    }

    // Scrubbing turns on Media3's scrubbing mode so every seek draws its frame, and keeps playWhenReady so a
    // playing video carries on from the new spot afterwards.
    @Test
    fun scrubbingDrivesMedia3ScrubbingMode() {
        val player = engine.createPlayer(source, loop = false, muted = true, startPositionMs = 0) as ExoVideoPlayer
        player.play()
        player.scrubTo(2_000)
        assertTrue(player.exo.isScrubbingModeEnabled)
        assertTrue(player.exo.playWhenReady)
        assertEquals(2_000L, player.positionMs)
        player.stopScrubbing()
        assertFalse(player.exo.isScrubbingModeEnabled)
        assertTrue(player.exo.playWhenReady)
        player.release()
    }
}
