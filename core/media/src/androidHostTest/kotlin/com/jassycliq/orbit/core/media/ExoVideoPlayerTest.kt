package com.jassycliq.orbit.core.media

import android.content.ComponentCallbacks2
import android.os.Looper
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ExoVideoPlayerTest {
    private val source = VideoSource(url = "https://example.com/clip.mp4", hlsUrl = null, isGif = false)
    private val engine = AndroidVideoEngine(RuntimeEnvironment.getApplication(), testVideoStreams())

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

    // Every player owns a surface: with no view on it there's nothing to capture, and releasing gives it back.
    @Test
    fun aPlayerWithoutAViewPreparesAndReleases() {
        val player = engine.createPlayer(source, loop = true, muted = true, startPositionMs = 1_500)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1_500L, player.positionMs)
        assertNull(player.captureFrame())
        player.release()
    }

    private fun newPlayer(url: String = source.url) =
        engine.createPlayer(VideoSource(url = url), loop = true, muted = true, startPositionMs = 0) as ExoVideoPlayer

    /** Lets the playback threads stop their players and the main thread take them back. */
    private fun settle(done: () -> Boolean) {
        val main = shadowOf(Looper.getMainLooper())
        repeat(200) {
            main.idle()
            if (done()) return
            Thread.sleep(10)
        }
        assertTrue("Still waiting", done())
    }

    private fun ExoVideoPlayer.retireFully() {
        retire {}
        settle { exo.mediaItemCount == 0 }
    }

    // Handing a player back makes the main thread wait for the decoder, unless the playback thread is done with it.
    @Test
    fun aRetiredPlayerStopsBeforeItIsHandedBack() {
        val player = newPlayer()
        var told = false
        player.retire { told = true }
        assertFalse(told)
        val next = newPlayer("https://example.com/next.mp4")
        assertNotSame("Still busy with its own video", player.exo, next.exo)
        settle { player.exo.mediaItemCount == 0 }
        assertTrue(told)
        assertEquals(Player.STATE_IDLE, player.exo.playbackState)
        assertFalse("Kept for the next video", player.exo.isReleased)
        next.release()
    }

    @Test
    fun theNextVideoPlaysOnTheSamePlayerWithNothingLeftOver() {
        val first = newPlayer()
        first.play()
        first.updateSpeed(2f)
        first.updateMuted(false)
        first.scrubTo(2_000)
        first.retireFully()

        val next = newPlayer("https://example.com/next.mp4")
        assertSame(first.exo, next.exo)
        assertEquals("https://example.com/next.mp4", next.exo.currentMediaItem?.localConfiguration?.uri.toString())
        assertEquals(1, next.exo.mediaItemCount)
        assertEquals(0L, next.exo.currentPosition)
        assertEquals(1f, next.exo.playbackParameters.speed)
        assertEquals(0f, next.exo.volume)
        assertFalse(next.exo.playWhenReady)
        assertFalse(next.exo.isScrubbingModeEnabled)
        assertNull("No shape until its own video says", next.aspectRatio)
        next.release()
    }

    // Its view can still be around for a moment, while another video already plays on the same player.
    @Test
    fun aRetiredPlayerLeavesTheNextVideoAlone() {
        val first = newPlayer()
        first.retireFully()
        val next = newPlayer("https://example.com/next.mp4")
        next.play()
        first.pause()
        first.seekTo(5_000)
        first.updateMuted(false)
        first.updateLoop(false)
        first.release()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(next.exo.playWhenReady)
        assertEquals(0L, next.exo.currentPosition)
        assertEquals(0f, next.exo.volume)
        assertEquals(Player.REPEAT_MODE_ONE, next.exo.repeatMode)
        assertEquals(1, next.exo.mediaItemCount)
        next.release()
    }

    @Test
    fun onlyAFewPlayersAreKeptAndNoneInTheBackground() {
        val players = List(5) { newPlayer("https://example.com/$it.mp4") }
        players.forEach { it.release() }
        settle { players.all { it.exo.mediaItemCount == 0 || it.exo.isReleased } }
        assertEquals(3, players.count { !it.exo.isReleased })
        RuntimeEnvironment.getApplication().onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
        assertTrue(players.all { it.exo.isReleased })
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
