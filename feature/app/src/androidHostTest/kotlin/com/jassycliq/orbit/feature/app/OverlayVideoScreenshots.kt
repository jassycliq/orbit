package com.jassycliq.orbit.feature.app

import android.graphics.Bitmap
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.OrbitSharedElementLayout
import com.jassycliq.orbit.core.designsystem.components.FlightPhase
import com.jassycliq.orbit.core.designsystem.components.currentMediaFlight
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
import com.jassycliq.orbit.core.media.VideoSurface
import com.jassycliq.orbit.core.media.rememberSharedVideoPlayer
import com.jassycliq.orbit.core.media.videoFlightSource
import com.jassycliq.orbit.core.media.videoInFlight
import com.jassycliq.orbit.core.navigation.ProvideNavigationBackDispatcher
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.feature.home.screen.HomeScreen
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.NavigatorDefaults
import com.slack.circuit.foundation.animation.AnimatedNavDecoration
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.ExperimentalCircuitApi
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.presenterOf
import com.slack.circuit.sharedelements.SharedElementTransitionScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * The report: a system back turned the playing video into its thumbnail at once, while a swipe down looked
 * different. Under the overlay every way out is one flight, and the video plays all the way home. Robolectric has
 * no decoder, so a stand-in player draws a red that brightens with each frame (the poster is grey). Pixels only, no goldens.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalCircuitApi::class)
class OverlayVideoScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navigator: Navigator
    private enum class RowVideo {
        Playing,

        /** Its turn to autoplay is over: the video's view is there, paused. */
        Paused,

        /** Only a thumbnail (compact rows, autoplay off): no view there takes the video over. */
        Thumbnail,
    }

    private var row = RowVideo.Playing
    private var shared: SharedTransitionScope? = null
    private val inFlight get() = shared?.isTransitionActive == true
    private var thumbnailMiddle = 0
    private val engine = RedEngine()
    private val players = SharedVideoPlayers(PlaybackMemory(), engine, HostedVideoLookup.None)

    /** The close button, or letting go of a swipe down: both just pop. */
    @Test
    fun closingPlaysAllTheWayHome() {
        start()
        compose.runOnIdle { navigator.pop() }
        assertPlaysOn(film(FRAMES))
    }

    /** A back swipe: the video plays under the finger, held half way, and on to the row once let go. */
    @Test
    fun backSwipePlaysAllTheWayHome() {
        start()
        val back = compose.activity.onBackPressedDispatcher
        compose.runOnIdle {
            back.dispatchOnBackStarted(BackEventCompat(0f, 1_000f, 0f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(BackEventCompat(10f, 1_000f, 0.05f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(BackEventCompat(200f, 1_000f, 0.5f, BackEventCompat.EDGE_LEFT))
        }
        val held = film(HELD_FRAMES)
        compose.runOnIdle { back.onBackPressed() }
        assertPlaysOn(held + film(FRAMES))
    }

    /**
     * The report (PR 99 didn't cure it): the original thumbnail for a frame or two, right as the video lands on it.
     * The viewer stays that long after the landing, and on a phone its picture is empty by then. So from the first
     * frame at rest the thumbnail shows the frame it was handed, never the viewer's picture (tinted blue here).
     */
    @Test
    fun aLandedThumbnailNoLongerNeedsTheViewer() {
        row = RowVideo.Thumbnail
        engine.tintsLive = true
        start()
        val back = compose.activity.onBackPressedDispatcher
        compose.runOnIdle {
            back.dispatchOnBackStarted(BackEventCompat(0f, 1_000f, 0f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(BackEventCompat(10f, 1_000f, 0.05f, BackEventCompat.EDGE_LEFT))
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { back.onBackPressed() }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { assertTrue("nothing flies", inFlight) }
        val atRest = thumbnailAtRest(FRAMES)
        assertTrue("never landed", atRest.isNotEmpty())
        atRest.forEachIndexed { frame, color ->
            assertTrue("frame $frame at rest isn't the video's last frame: $color", color.red > 0.3f && color.green < 0.05f && color.blue < 0.05f)
        }
    }

    /**
     * The report: the thumbnail's picture changed again a moment after the video had landed on it. The viewer is still
     * there for a frame or two, and a player that ran on until it went left a later frame on the thumbnail.
     */
    @Test
    fun aLandedThumbnailNeverChanges() = assertRestsOnOneFrame(RowVideo.Thumbnail)

    /** Both panes' width: nothing about the landing differs there. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun aLandedThumbnailNeverChangesTablet() = assertRestsOnOneFrame(RowVideo.Thumbnail)

    /** A row whose turn to play is over shows its paused video again: on the frame that landed, not a later one. */
    @Test
    fun aLandedVideoThatIsPausedInItsRowNeverChanges() = assertRestsOnOneFrame(RowVideo.Paused)

    private fun assertRestsOnOneFrame(kind: RowVideo) {
        row = kind
        start()
        // Only the viewer has played it so far: on until its red changes with every frame.
        compose.mainClock.advanceTimeBy(2 * SETTLE_MS)
        compose.waitForIdle()
        compose.runOnIdle { navigator.pop() }
        val atRest = thumbnailAtRest(2 * FRAMES)
        assertTrue("never landed", atRest.size > FRAMES)
        assertTrue("not the moving video: $atRest", atRest.first().let { it.red > FIRST_RED / 255f && it.red < 1f && it.green < 0.05f && it.blue < 0.05f })
        assertEquals("the picture changed after it landed", 1, atRest.distinct().size)
    }

    /** The middle of the thumbnail in each of the next [frames] frames in which nothing flies. */
    private fun thumbnailAtRest(frames: Int): List<Color> = List(frames) {
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        Color(image.getPixel(image.width / 2, thumbnailMiddle)).takeUnless { inFlight }
    }.filterNotNull()

    /** Never the poster, never standing still for long, never an earlier frame. */
    private fun assertPlaysOn(reds: List<Int?>) {
        reds.forEachIndexed { frame, red -> assertTrue("frame $frame shows the poster: $reds", red != null) }
        val shown = reds.filterNotNull()
        assertTrue("the picture jumps back: $reds", shown.zipWithNext().all { (before, after) -> after >= before })
        assertTrue("the picture stands still: $reds", shown.distinct().size > shown.size * 3 / 4)
    }

    /** The red of the video in each of the next [frames] frames, wherever it is on the middle line; null if it's gone. */
    private fun film(frames: Int): List<Int?> = List(frames) {
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        (0 until image.height step 8).mapNotNull { y ->
            val color = Color(image.getPixel(image.width / 2, y))
            (color.red * 255).toInt().takeIf { it > 60 && color.green < 0.05f && color.blue < 0.05f }
        }.maxOrNull()
    }

    private fun start() {
        compose.mainClock.autoAdvance = false
        val circuit = Circuit.Builder()
            .addPresenter<HomeScreen, Ui> { _, _, _ -> presenterOf(body = { Ui }) }
            .addUi<HomeScreen, Ui>(content = { _, modifier -> Row(modifier) })
            .addPresenter<MediaViewerScreen, Ui> { _, _, _ -> presenterOf(body = { Ui }) }
            .addUi<MediaViewerScreen, Ui>(content = { _, modifier -> Viewer(modifier) })
            .build()
        compose.setContent {
            OrbitSurface(dark = true, pureBlack = false) {
                ProvideNavigationBackDispatcher {
                    CircuitCompositionLocals(circuit) {
                        CompositionLocalProvider(LocalSharedVideoPlayers provides players) {
                            OrbitSharedElementLayout {
                                val stack = rememberSaveableNavStack(HomeScreen)
                                navigator = rememberCircuitNavigator(stack, onRootPop = {}, enableBackHandler = false)
                                val decoration = OverlayNavDecoration(AnimatedNavDecoration(emptyMap(), NavigatorDefaults.DefaultDecoratorFactory))
                                NavigableCircuitContent(navigator = navigator, navStack = stack, decoration = decoration)
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        compose.runOnIdle { navigator.goTo(VIEWER) }
        repeat(2) {
            compose.mainClock.advanceTimeBy(SETTLE_MS)
            compose.waitForIdle()
        }
    }

    private data object Ui : CircuitUiState

    @Composable
    private fun Row(modifier: Modifier) {
        SharedElementTransitionScope(content = { SideEffect { shared = this } })
        Box(modifier.fillMaxSize().padding(16.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).onGloballyPositioned { thumbnailMiddle = it.boundsInRoot().center.y.toInt() }) {
                Box(Modifier.fillMaxSize().orbitSharedElement(MEDIA_KEY).background(Color.Gray).videoInFlight(SOURCE))
                if (row != RowVideo.Thumbnail) {
                    InlineVideo(
                        source = SOURCE,
                        muted = true,
                        onToggleMute = {},
                        showProgress = false,
                        active = row == RowVideo.Playing,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    /** The viewer's shape: the video's own view full screen, and what flies in its place. */
    @Composable
    private fun Viewer(modifier: Modifier) {
        val flying = currentMediaFlight().phase != FlightPhase.Open
        Box(modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            val video = rememberSharedVideoPlayer(SOURCE, active = true, loop = true, muted = false)
            VideoSurface(video, Modifier.fillMaxSize().videoFlightSource(video, flying))
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .orbitSharedElement(MEDIA_KEY)
                    .graphicsLayer { alpha = if (flying) 1f else 0f }
                    .background(Color.Gray)
                    .videoInFlight(SOURCE),
            )
        }
    }

    private class RedEngine : VideoEngine {
        /** Tints what the player's own view draws, to tell it from a frame taken from it. */
        var tintsLive = false

        override fun createPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer = RedPlayer(tintsLive)
        override fun preload(source: VideoSource, startPositionMs: Long) = VideoPreload.None
    }

    /** Brightens by a step every other frame while a view draws it; each new view takes [START_FRAMES] to begin. */
    private class RedPlayer(private val tintsLive: Boolean) : VideoPlayer() {
        private var frame by mutableIntStateOf(0)
        private var running = true
        private val color get() = Color(red = FIRST_RED + (frame - PLAYED).coerceIn(0, 175), green = 0, blue = 0)

        init {
            aspectRatio = 16f / 9f
        }

        @Composable
        override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) {
            var ready by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                repeat(START_FRAMES) { withFrameNanos {} }
                ready = true
                onDrawingChange(true)
                while (true) withFrameNanos { if (running) frame++ }
            }
            DisposableEffect(Unit) {
                onDispose {
                    leaveView()
                    onDrawingChange(false)
                }
            }
            Box(
                modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
                content = { Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).drawBehind { if (ready) drawRect(if (tintsLive) color.copy(blue = 1f) else color) }) },
            )
        }

        override fun captureFrame(): ImageBitmap =
            Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888).apply { eraseColor(color.toArgb()) }.asImageBitmap()

        /** As on a phone, where the playback thread is a few frames further by the time it copies and stops. */
        override fun retire(onLastFrame: (ImageBitmap?) -> Unit) {
            frame += LATE_FRAMES
            super.retire(onLastFrame)
        }

        override fun play() {
            running = true
        }

        override fun pause() {
            running = false
        }

        override fun updateMuted(muted: Boolean) = Unit
        override fun seekTo(positionMs: Long) = Unit
        override fun updateSpeed(speed: Float) = Unit
        override fun updateLoop(loop: Boolean) = Unit
        override fun refresh() = Unit
        override fun release() = Unit
    }

    private companion object {
        const val MEDIA_KEY = "media"
        const val URL = "https://v.example.com/clip.mp4"
        val SOURCE = VideoSource(URL)
        val VIEWER = MediaViewerScreen(listOf(MediaItem(URL, isVideo = true, width = 1600, height = 900)))
        const val FIRST_RED = 80
        const val START_FRAMES = 3
        const val LATE_FRAMES = 5
        const val SETTLE_MS = 1_000L
        const val HELD_FRAMES = 10
        const val FRAMES = 60

        /** Frames played before a close starts, so the red has room to brighten through it. */
        const val PLAYED = 150
    }
}
