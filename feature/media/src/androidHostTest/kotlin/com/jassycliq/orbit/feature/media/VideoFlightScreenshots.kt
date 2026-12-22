package com.jassycliq.orbit.feature.media

import android.graphics.Bitmap
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.OrbitSharedElementLayout
import com.jassycliq.orbit.core.designsystem.components.orbitSharedElement
import com.jassycliq.orbit.core.media.HostedVideoLookup
import com.jassycliq.orbit.core.media.InlineVideo
import com.jassycliq.orbit.core.media.LocalSharedVideoPlayers
import com.jassycliq.orbit.core.media.PlaybackMemory
import com.jassycliq.orbit.core.media.SharedVideoPlayers
import com.jassycliq.orbit.core.media.VideoEngine
import com.jassycliq.orbit.core.media.VideoPlayer
import com.jassycliq.orbit.core.media.VideoPreload
import com.jassycliq.orbit.core.media.VideoSource
import com.jassycliq.orbit.core.media.videoInFlight
import com.jassycliq.orbit.core.navigation.PostMediaKey
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.presenterOf
import kotlin.math.abs
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.jassycliq.orbit.core.media.warmVideoOnPress
import com.jassycliq.orbit.core.model.Media
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * The report: a delay between tapping a thumbnail and the video. The flight into the viewer carries the video:
 * the frame the row was on, then the video playing, with no frame of the poster in between. Robolectric has no
 * decoder, so a stand-in player draws a red that brightens with each frame (the poster is grey). Pixels only, no goldens.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
class VideoFlightScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var navigator: Navigator
    private var showControls = false
    private val engine = FakeEngine()
    private val players = SharedVideoPlayers(PlaybackMemory(), engine, HostedVideoLookup.None)

    /** Tapped while it plays in the row: every frame of the flight is video, and it keeps moving. */
    @Test
    fun aPlayingVideoKeepsPlayingThroughTheFlight() {
        start(inline = true)
        val reds = open()
        reds.forEachIndexed { frame, red -> assertTrue("frame $frame shows the poster: $reds", red != null) }
        val flight = reds.take(FLIGHT_FRAMES).filterNotNull()
        assertTrue("the picture stands still in flight: $reds", flight.distinct().size > FLIGHT_FRAMES / 3)
    }

    /** A thumbnail that never played: the video takes over from the poster mid-flight, once it has a frame, and stays. */
    @Test
    fun aVideoOpenedFromAThumbnailStartsInFlight() {
        start(inline = false)
        val reds = open()
        val first = reds.indexOfFirst { it != null }
        assertTrue("no video during the flight: $reds", first in 0 until FLIGHT_FRAMES)
        assertTrue("the poster came back: $reds", reds.drop(first).all { it != null })
    }

    /**
     * The close button and the video's controls come up at the start of the flight, not once it has settled, and
     * draw over the media that flies; they go as soon as the viewer leaves.
     */
    @Test
    fun controlsShowFromTheStart() = controlsInFlight()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun controlsShowFromTheStartFoldable() = controlsInFlight()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun controlsShowFromTheStartTablet() = controlsInFlight()

    private fun controlsInFlight() {
        showControls = true
        start(inline = true)
        val controls = listOf("Close", "Pause", "Play") // not-ui-text: finds the buttons
        fun shown() = controls.map { compose.onAllNodesWithContentDescription(it).fetchSemanticsNodes().size }
        compose.runOnIdle { navigator.goTo(viewer()) }
        repeat(EARLY_FRAMES) { frame() }
        val (close, pause, play) = shown()
        assertEquals("close button", 1, close)
        assertEquals("video controls", 1, pause + play)
        // Faded in and in front: the button's own color, wherever the media is on its way.
        repeat(EARLY_FRAMES) { frame() }
        val inFlight = closeButton()
        compose.mainClock.advanceTimeBy(HOLD_ENDS_MS)
        compose.waitForIdle()
        assertEquals(closeButton(), inFlight)
        val button = compose.onNodeWithContentDescription("Close").fetchSemanticsNode().boundsInRoot.run { Offset(left + width / 5, center.y) } // not-ui-text: finds the button
        assertEquals(inFlight, pixelAt(button))
        compose.runOnIdle { navigator.pop() }
        repeat(FLIGHT_FRAMES) { frame() }
        // Its nudge can outlast its fade, so the button is judged by what's drawn.
        assertNotEquals("close button gone once it leaves", inFlight, pixelAt(button))
        assertEquals("video controls gone once it leaves", listOf(0, 0), shown().drop(1))
    }

    /** The color just inside the close button's left edge. */
    private fun closeButton(): Int {
        val image = compose.onNodeWithContentDescription("Close").captureToImage().asAndroidBitmap() // not-ui-text: finds the button
        return image.getPixel(image.width / 5, image.height / 2)
    }

    private fun pixelAt(point: Offset): Int = compose.onRoot().captureToImage().asAndroidBitmap().getPixel(point.x.toInt(), point.y.toInt())

    private fun frame() {
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    /** Back from the viewer, a thumbnail rests on the frame the video was on, not its poster, with the player gone. */
    @Test
    fun aThumbnailKeepsTheFrameTheViewerLeftOn() {
        start(inline = false)
        open()
        compose.runOnIdle { navigator.pop() }
        compose.mainClock.advanceTimeBy(HOLD_ENDS_MS)
        compose.waitForIdle()
        assertTrue(engine.built.single().released)
        val thumbnail = compose.onNodeWithTag(THUMBNAIL).captureToImage().asAndroidBitmap()
        assertTrue("the poster is back", videoRed(thumbnail.getPixel(thumbnail.width / 2, thumbnail.height / 2)) != null)
    }

    /** The finger landing on the thumbnail builds the player; the tap's viewer gets that one. */
    @Test
    fun pressingAThumbnailBuildsThePlayer() {
        start(inline = false)
        compose.onNodeWithTag(THUMBNAIL).performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(PRESS_MS)
        assertEquals(1, engine.built.size)
        compose.onNodeWithTag(THUMBNAIL).performTouchInput { up() }
        open()
        compose.mainClock.advanceTimeBy(HOLD_ENDS_MS)
        assertEquals(1, engine.built.size)
        assertFalse(engine.built.single().released)
    }

    /** The start of a scroll lets go of the player at once, and a quick one never builds it. */
    @Test
    fun scrollingOffAThumbnailLetsGo() {
        start(inline = false)
        compose.onNodeWithTag(THUMBNAIL).performTouchInput { down(center); moveBy(Offset(0f, 200f)) }
        compose.mainClock.advanceTimeBy(PRESS_MS)
        assertEquals(0, engine.built.size)
        compose.onNodeWithTag(THUMBNAIL).performTouchInput { up() }
        compose.onNodeWithTag(THUMBNAIL).performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(PRESS_MS)
        compose.onNodeWithTag(THUMBNAIL).performTouchInput { moveBy(Offset(0f, 200f)) }
        compose.mainClock.advanceTimeBy(PRESS_MS)
        assertTrue(engine.built.single().released)
    }

    /** Opens the viewer and returns the red at the media's middle in each frame; null where it isn't the video. */
    private fun open(): List<Int?> {
        compose.runOnIdle { navigator.goTo(viewer()) }
        return List(FRAMES) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            // The media flies from the top left to the center: find the video on that diagonal (the
            // brightest sample, as one may land on a blended edge).
            (0..SAMPLES).mapNotNull { step -> videoRed(image.getPixel(image.width * step / (2 * SAMPLES), image.height * step / (2 * SAMPLES))) }.maxOrNull()
        }
    }

    private fun viewer() = MediaViewerScreen(listOf(ITEM), postId = POST_ID, fromPostMedia = true)

    private fun videoRed(pixel: Int): Int? {
        val color = Color(pixel)
        return (color.red * 255).toInt().takeIf { color.red > 0.3f && abs(color.green - color.blue) < 0.05f && color.green < color.red * 0.4f }
    }

    private fun start(inline: Boolean) {
        compose.mainClock.autoAdvance = false
        val circuit = Circuit.Builder()
            .addPresenter<PostScreen, Ui> { _, _, _ -> presenterOf(body = { Ui }) }
            .addUi<PostScreen, Ui>(content = { _, modifier -> Row(inline, modifier) })
            .addPresenter<MediaViewerScreen, MediaViewerState> { _, _, _ -> presenterOf(body = { viewerState() }) }
            .addUi<MediaViewerScreen, MediaViewerState>(content = { state, modifier -> MediaViewerUi(state, modifier) })
            .build()
        compose.setContent {
            OrbitSurface(dark = true, pureBlack = false) {
                CompositionLocalProvider(LocalSharedVideoPlayers provides players) {
                    CircuitCompositionLocals(circuit) {
                        OrbitSharedElementLayout {
                            val stack = rememberSaveableNavStack(PostScreen("root"))
                            navigator = rememberCircuitNavigator(stack, onRootPop = {})
                            NavigableCircuitContent(navigator = navigator, navStack = stack)
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    /** A row's media: a thumbnail, or a large poster with the video playing over it. */
    @Composable
    private fun Row(inline: Boolean, modifier: Modifier) {
        Column(modifier.fillMaxSize().padding(8.dp)) {
            Box(if (inline) Modifier.fillMaxWidth().aspectRatio(16f / 9f) else Modifier.size(72.dp).testTag(THUMBNAIL).warmVideoOnPress(VIDEO)) {
                Box(Modifier.fillMaxSize().orbitSharedElement(PostMediaKey(POST_ID)).background(Color.Gray).videoInFlight(SOURCE))
                if (inline) InlineVideo(SOURCE, muted = true, onToggleMute = {}, showProgress = false, modifier = Modifier.fillMaxSize())
            }
        }
    }

    // Settings arrive a frame after the viewer, as they do from the DataStore.
    @Composable
    private fun viewerState(): MediaViewerState {
        var playback by remember { mutableStateOf<ViewerPlayback?>(null) }
        LaunchedEffect(Unit) { playback = ViewerPlayback(showControls = showControls) }
        return MediaViewerState(
            items = listOf(ITEM),
            startIndex = 0,
            hasComments = false,
            isSaving = false,
            message = null,
            sharedKey = PostMediaKey(POST_ID),
            playback = playback,
            eventSink = {},
        )
    }

    private data object Ui : CircuitUiState

    private class FakeEngine : VideoEngine {
        val built = mutableListOf<FakePlayer>()

        override fun createPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer =
            FakePlayer().also { built += it }

        override fun preload(source: VideoSource, startPositionMs: Long) = VideoPreload.None
    }

    /** Draws a brighter red each frame, starting [START_FRAMES] after a view first shows it. */
    private class FakePlayer : VideoPlayer() {
        private var frame by mutableIntStateOf(0)
        private var drawing = false

        init {
            aspectRatio = 16f / 9f
        }
        var released = false
            private set
        private val color get() = Color(red = 100 + frame % 150, green = 0, blue = 0)

        @Composable
        override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) {
            var ready by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                repeat(START_FRAMES) { withFrameNanos {} }
                ready = true
                drawing = true
                onDrawingChange(true)
                while (true) withFrameNanos { frame++ }
            }
            DisposableEffect(Unit) { onDispose { leaveView(); onDrawingChange(false) } }
            // The whole 16:9 picture, fitted in the viewer; the row is that shape already.
            Box(
                modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
                content = { Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).drawBehind { if (ready) drawRect(color) }) },
            )
        }

        override fun captureFrame(): ImageBitmap? =
            if (drawing) Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888).apply { eraseColor(color.toArgb()) }.asImageBitmap() else null

        override fun play() = Unit
        override fun pause() = Unit
        override fun updateMuted(muted: Boolean) = Unit
        override fun seekTo(positionMs: Long) = Unit
        override fun updateSpeed(speed: Float) = Unit
        override fun updateLoop(loop: Boolean) = Unit
        override fun refresh() = Unit
        override fun release() {
            released = true
        }
    }

    private companion object {
        const val POST_ID = "p1"
        const val URL = "https://v.example.com/clip.mp4"
        val SOURCE = VideoSource(URL)
        val ITEM = MediaItem(URL, isVideo = true, width = 1600, height = 900, posterUrl = "https://v.example.com/poster.jpg")
        const val THUMBNAIL = "thumbnail"
        val VIDEO = Media.Video(URL, null, 1600, 900, null, isGif = false)
        const val PRESS_MS = 100L
        const val HOLD_ENDS_MS = 3_000L
        const val START_FRAMES = 3
        const val FLIGHT_FRAMES = 14

        /** Early in the flight, which takes about 50 frames to settle. */
        const val EARLY_FRAMES = 8
        const val FRAMES = 60
        const val SAMPLES = 40
    }
}
