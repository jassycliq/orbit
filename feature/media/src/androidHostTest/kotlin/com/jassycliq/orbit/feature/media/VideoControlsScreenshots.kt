package com.jassycliq.orbit.feature.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.media.HostedVideoLookup
import com.jassycliq.orbit.core.media.LocalSharedVideoPlayers
import com.jassycliq.orbit.core.media.PlaybackMemory
import com.jassycliq.orbit.core.media.SharedVideoPlayers
import com.jassycliq.orbit.core.media.VideoEngine
import com.jassycliq.orbit.core.media.VideoPlayer
import com.jassycliq.orbit.core.media.VideoPreload
import com.jassycliq.orbit.core.media.VideoSource
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.LARGEST_FONT_SCALE
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.goldenPath
import com.jassycliq.orbit.feature.media.screen.MediaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/** The viewer's scrub bar and buttons, over a stand-in player with a bright picture (Robolectric has no decoder). */
class VideoControlsScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private val player = StillPlayer()
    private val events = mutableListOf<MediaViewerEvent>()


    @Test
    fun playing() = golden("video_controls_playing")

    @Test
    fun paused() {
        start()
        compose.onNodeWithContentDescription("Pause").performClick() // not-ui-text: finds the button
        settle()
        capture("video_controls_paused")
    }

    /** The bar keeps its light violet over the picture in the light theme too. */
    @Test
    fun playingLight() = golden("video_controls_playing_light", dark = false)

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun playingTablet() = golden("video_controls_playing_tablet")

    @Test
    fun largestFont() = golden("video_controls_largest_font", fontScale = LARGEST_FONT_SCALE)

    /** The linked post's toolbar has the bottom; the controls sit on top of it. */
    @Test
    fun aboveTheLinkedPostToolbar() = golden("video_controls_linked_post", linkedPost = Fixtures.post("linked", "Our trip", score = 4321, comments = 87))

    /** Only the bar and the time over the finger are left, and the frame follows the finger. */
    @Test
    fun scrubbingClearsTheScreen() {
        start()
        bar().performTouchInput {
            down(Offset(width * 0.25f, centerY))
            repeat(10) { moveBy(Offset(width * 0.05f, 0f)) }
        }
        settle()
        assertTrue(player.isScrubbing)
        assertEquals(0.75f, player.progress, 0.01f)
        assertEquals("the chrome steps back", 0, compose.onAllNodesWithContentDescription("Close").fetchSemanticsNodes().size) // not-ui-text: finds the button
        capture("video_controls_scrubbing")
        bar().performTouchInput { up() }
        settle()
        assertFalse(player.isScrubbing)
        assertTrue("carries on playing", player.isPlaying)
        assertEquals(1, compose.onAllNodesWithContentDescription("Close").fetchSemanticsNodes().size) // not-ui-text: finds the button
    }

    /** A drag across the picture with the controls hidden brings up the bar for as long as it lasts. */
    @Test
    fun draggingThePictureShowsTheBar() {
        start(showControls = false)
        assertEquals(0, bars())
        compose.onRoot().performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(width * 0.03f, 0f)) }
        }
        settle()
        assertTrue(player.isScrubbing)
        assertEquals(1, bars())
        compose.onRoot().performTouchInput { up() }
        settle()
        assertEquals(0, bars())
    }

    @Test
    fun aTapSeeksAndLeavesTheControlsUp() {
        start()
        bar().performTouchInput { down(Offset(width * 0.8f, centerY)); up() }
        settle()
        assertEquals(0.8f, player.progress, 0.01f)
        assertFalse(player.isScrubbing)
        assertEquals(1, bars())
    }

    /** Grabbing the playhead a little off its middle doesn't move it. */
    @Test
    fun thePlayheadDoesNotJumpToTheFinger() {
        start()
        val before = player.progress
        bar().performTouchInput {
            down(Offset(width * before + 30f, centerY))
            repeat(20) { moveBy(Offset(width * 0.02f, 0f)) }
        }
        settle()
        val slop = 0.06f
        assertTrue("moved ${player.progress - before}", player.progress - before in 0.4f - slop..0.4f + 0.001f)
        bar().performTouchInput { up() }
    }

    /** Down is still the viewer's: it dismisses, and never seeks. */
    @Test
    fun draggingDownFromTheBarDismisses() {
        start()
        bar().performTouchInput {
            down(Offset(width * 0.8f, centerY))
            repeat(10) { moveBy(Offset(0f, -60f), delayMillis = 8) }
            up()
        }
        settle()
        assertEquals(listOf(START / DURATION.toFloat()), listOf(player.progress))
        assertFalse(player.isScrubbing)
    }

    @Test
    fun accessibilityServicesSeek() {
        start()
        bar().performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }
        settle()
        assertEquals(DURATION / 2, player.positionMs)
        assertFalse(player.isScrubbing)
    }

    /** Each tap after the double tap adds ten seconds. */
    @Test
    fun doubleTappingASideSkips() {
        start()
        tap(0.85f, times = 2)
        assertEquals(START + 10_000, player.positionMs)
        tap(0.85f, times = 1)
        assertEquals(START + 20_000, player.positionMs)
        settle()
        assertEquals("the taps leave the controls up", 1, bars())
        tap(0.15f, times = 2)
        assertEquals(START + 10_000, player.positionMs)
    }

    /** Once a run of skips is over, one tap is just a tap. */
    @Test
    fun aLateTapHidesTheControls() {
        start()
        tap(0.85f, times = 2)
        settle()
        tap(0.85f, times = 1)
        settle()
        assertEquals(START + 10_000, player.positionMs)
        assertEquals(0, bars())
    }

    @Test
    fun doubleTappingTheMiddleDoesNothing() {
        start()
        tap(0.5f, times = 2)
        settle()
        assertEquals(START, player.positionMs)
        assertEquals(1, bars())
    }

    /** Quick taps a third of the way down, clear of the buttons. */
    private fun tap(x: Float, times: Int) {
        compose.onRoot().performTouchInput {
            repeat(times) {
                down(Offset(width * x, height / 3f))
                advanceEventTime(30)
                up()
                advanceEventTime(80)
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    @Test
    fun savesWithOneTap() {
        start()
        compose.onNodeWithContentDescription("Download video").performClick() // not-ui-text: finds the button
        settle()
        assertTrue("$events", events.single() is MediaViewerEvent.Save)
    }

    @Test
    fun theControlsGoByThemselvesWhileItPlays() {
        start()
        assertEquals(1, bars())
        leaveAlone(CONTROLS_TIMEOUT_MS)
        assertEquals(0, bars())
        compose.onNodeWithContentDescription("Download video").assertDoesNotExist() // not-ui-text: finds the button
    }

    @Test
    fun aPausedVideoKeepsItsControls() {
        start()
        player.pause()
        leaveAlone(CONTROLS_TIMEOUT_MS * 2)
        assertEquals(1, bars())
        player.play()
        leaveAlone(CONTROLS_TIMEOUT_MS)
        assertEquals("playing on starts the wait", 0, bars())
    }

    /** A finger holds the wait, and lifting it starts a new one. */
    @Test
    fun aFingerKeepsTheControls() {
        start()
        bar().performTouchInput { down(center) }
        leaveAlone(CONTROLS_TIMEOUT_MS * 2)
        bar().performTouchInput { up() }
        leaveAlone(CONTROLS_TIMEOUT_MS / 2)
        assertEquals(1, bars())
        leaveAlone(CONTROLS_TIMEOUT_MS)
        assertEquals(0, bars())
    }

    /** With the controls hidden a skip brings up only the bar, and takes it away again. */
    @Test
    fun aSkipShowsTheBar() {
        start(showControls = false)
        assertEquals(0, bars())
        tap(0.85f, times = 2)
        compose.mainClock.advanceTimeBy(300)
        assertEquals(1, bars())
        compose.onNodeWithContentDescription("Download video").assertDoesNotExist() // not-ui-text: finds the button
        settle()
        assertEquals(0, bars())
    }

    /** [ms], and the fade after it. */
    private fun leaveAlone(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        settle()
    }

    private fun bar() = compose.onNodeWithContentDescription(BAR)

    private fun bars() = compose.onAllNodesWithContentDescription(BAR).fetchSemanticsNodes().size

    private fun golden(name: String, dark: Boolean = true, fontScale: Float = 1f, linkedPost: Post? = null) {
        start(dark, fontScale, linkedPost)
        capture(name)
    }

    private fun capture(name: String) = compose.onRoot().captureRoboImage(goldenPath(name))

    private fun settle() {
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
    }

    private fun start(dark: Boolean = true, fontScale: Float = 1f, linkedPost: Post? = null, showControls: Boolean = true) {
        // The wave rolls for as long as the video plays, so the clock only moves when told to.
        compose.mainClock.autoAdvance = false
        val state = MediaViewerState(
            items = listOf(MediaItem(URL, isVideo = true, width = 900, height = 1600)),
            startIndex = 0,
            hasComments = true,
            isSaving = false,
            message = null,
            playback = ViewerPlayback(showControls = showControls),
            linkedPost = linkedPost,
            eventSink = { events += it },
        )
        val players = SharedVideoPlayers(PlaybackMemory(), Engine(player), HostedVideoLookup.None)
        compose.setContent {
            CompositionLocalProvider(
                LocalSharedVideoPlayers provides players,
                content = { OrbitSurface(dark = dark, pureBlack = false, fontScale = fontScale, content = { MediaViewerUi(state) }) },
            )
        }
        settle()
    }

    private class Engine(private val player: VideoPlayer) : VideoEngine {
        override fun createPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer = player

        override fun preload(source: VideoSource, startPositionMs: Long) = VideoPreload.None
    }

    /** Plays without its position moving, so the goldens hold still. */
    private class StillPlayer : VideoPlayer() {
        init {
            aspectRatio = 9f / 16f
            isBuffering = false
            durationMs = DURATION
            positionMs = START
        }

        @Composable
        override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) {
            LaunchedEffect(Unit) { onDrawingChange(true) }
            Box(modifier.fillMaxSize().background(PICTURE))
        }

        override fun play() {
            isPlaying = true
        }

        override fun pause() {
            isPlaying = false
        }

        override fun updateMuted(muted: Boolean) {
            isMuted = muted
        }

        override fun seekTo(positionMs: Long) {
            this.positionMs = positionMs
        }

        override fun updateSpeed(speed: Float) = Unit
        override fun updateLoop(loop: Boolean) = Unit
        override fun refresh() = Unit
        override fun release() = Unit
    }

    private companion object {
        const val URL = "https://v.example.com/clip.mp4"
        const val BAR = "Position in the video"
        const val DURATION = 84_000L
        const val START = 21_000L
        const val SETTLE_MS = 1_500L
        val PICTURE = Brush.verticalGradient(listOf(Color(0xFF9FC9E8), Color(0xFFF6E3B4), Color(0xFFE9B46A)))
    }
}
