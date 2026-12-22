@file:OptIn(ExperimentalCircuitApi::class)

package com.jassycliq.orbit.screenshots

import android.graphics.Bitmap
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.jassycliq.orbit.core.designsystem.components.FlightPhase
import com.jassycliq.orbit.core.designsystem.components.LocalMediaFlight
import com.jassycliq.orbit.core.designsystem.components.MediaFlight
import com.jassycliq.orbit.core.designsystem.components.OrbitSharedElementLayout
import com.jassycliq.orbit.core.designsystem.components.orbitSharedElement
import com.jassycliq.orbit.core.media.HostedVideoLookup
import com.jassycliq.orbit.core.media.LocalRotationRequests
import com.jassycliq.orbit.core.media.LocalSharedVideoPlayers
import com.jassycliq.orbit.core.media.PlaybackMemory
import com.jassycliq.orbit.core.media.RotationRequests
import com.jassycliq.orbit.core.media.SharedVideoPlayers
import com.jassycliq.orbit.core.media.VideoEngine
import com.jassycliq.orbit.core.media.VideoPlayer
import com.jassycliq.orbit.core.media.VideoPreload
import com.jassycliq.orbit.core.media.VideoSource
import com.jassycliq.orbit.core.media.videoInFlight
import com.jassycliq.orbit.core.navigation.PostMediaKey
import com.jassycliq.orbit.core.navigation.ProvideNavigationBackDispatcher
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.PlainPictures
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.feature.app.OverlayNavDecoration
import com.jassycliq.orbit.feature.media.MediaViewerEvent
import com.jassycliq.orbit.feature.media.MediaViewerState
import com.jassycliq.orbit.feature.media.MediaViewerUi
import com.jassycliq.orbit.feature.media.ViewerPlayback
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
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
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * The real viewer over a real stack, taken through the phases of its [MediaFlight] frame by frame: every way out closes
 * it once, and what depends on whether its media has landed (video, status bar icons, rotation) changes hands when it does.
 */
class MediaFlightScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val pictures = PlainPictures(160, 90) { if ("green" in it) Color.Green else Color.Red }

    private val engine = LogEngine()
    private val players = SharedVideoPlayers(PlaybackMemory(), engine, HostedVideoLookup.None)
    private val rotation = RotationRequests()
    private lateinit var navigator: Navigator
    private var depth = { -1 }

    /** Whether the first thumbnail is in the list. */
    private var firstRow by mutableStateOf(true)

    /** Where the first thumbnail is, once it shows a red frame of its own. */
    private var thumbnail: Rect? = null

    /** The flight of the viewer that was composed last. */
    private var flight: MediaFlight? = null
    private val phase get() = flight!!.phase

    @Test
    fun everyWayOutClosesOnceOnPhone() = everyWayOutClosesOnce()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun everyWayOutClosesOnceOnFoldable() = everyWayOutClosesOnce()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun everyWayOutClosesOnceOnTablet() = everyWayOutClosesOnce()

    /** Each way of closing, twice in a row, from every phase in which the viewer has the input. */
    private fun everyWayOutClosesOnce() {
        start()
        go(PostScreen("second"))
        for (id in listOf("p0", null)) {
            for (from in listOf(FlightPhase.Opening, FlightPhase.Open, FlightPhase.Held)) {
                for ((first, second) in listOf(::back to ::back, ::flick to ::back)) {
                    val case = "${id ?: "no thumbnail"}, $from, ${first.name} then ${second.name}"
                    open(id, "red", settle = false)
                    // Without a thumbnail a drag doesn't start a flight, but it's still a drag.
                    when (from) {
                        FlightPhase.Opening -> frames(4)
                        FlightPhase.Held -> { frames(SETTLE); dragALittle(); frames(1) }
                        else -> frames(SETTLE)
                    }
                    if (id != null) assertEquals(from, phase, case)
                    first()
                    second()
                    letGo()
                    frames(SETTLE)
                    assertEquals(2, depth(), case)
                }
            }
        }
    }

    /** With nothing to land on, a flick carries the media off screen before the viewer closes; back may come meanwhile. */
    @Test
    fun backDuringTheExitClosesOnlyTheViewer() {
        start()
        go(PostScreen("second"))
        var wait = 0
        do {
            open(null, "red")
            flick()
            frames(wait)
            // Until the viewer has gone, and in the very frame it goes, back is its own.
            val closing = depth() == 3
            back()
            frames(SETTLE)
            assertEquals(2, depth(), "back after $wait frames")
            wait++
        } while (closing)
        assertTrue(wait > 3, "the media flies off for a few frames")
    }

    @Test
    fun barsAndRotationGoBackAsItClosesOnPhone() = barsAndRotationGoBackAsItCloses()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun barsAndRotationGoBackAsItClosesOnFoldable() = barsAndRotationGoBackAsItCloses()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun barsAndRotationGoBackAsItClosesOnTablet() = barsAndRotationGoBackAsItCloses()

    private fun barsAndRotationGoBackAsItCloses() {
        start()
        open("p0", "red", video = true)
        assertEquals(FlightPhase.Open, phase)
        assertEquals(false, darkIcons)
        assertEquals(1, rotation.count)
        back()
        frames(2)
        assertEquals(FlightPhase.Landing, phase)
        assertEquals(true, darkIcons)
        assertEquals(0, rotation.count)
        // Closed while it's still opening, too.
        frames(SETTLE)
        open("p0", "red", settle = false)
        frames(4)
        assertEquals(FlightPhase.Opening, phase)
        back()
        frames(2)
        assertEquals(true, darkIcons)
        assertEquals(0, rotation.count)
    }

    /** A back swipe takes the bars past halfway, and gives them back with the media when it's let go. */
    @Test
    fun backSwipeHoldsTheFlight() {
        start()
        open("p0", "red", video = true)
        engine.log.clear()
        val back = compose.activity.onBackPressedDispatcher
        act { back.dispatchOnBackStarted(event(0f)) }
        act { back.dispatchOnBackProgressed(event(0.3f)) }
        frames(3)
        assertEquals(FlightPhase.Held, phase)
        assertEquals(false, darkIcons)
        assertEquals(1, rotation.count)
        act { back.dispatchOnBackProgressed(event(0.9f)) }
        frames(3)
        assertEquals(FlightPhase.Held, phase)
        assertEquals(true, darkIcons)
        act { back.dispatchOnBackCancelled() }
        frames(SETTLE)
        assertEquals(FlightPhase.Open, phase)
        assertEquals(false, darkIcons)
        assertTrue(engine.log.none { "pause" in it }, "it played on: ${engine.log}")
        back()
        frames(SETTLE)
        assertEquals(1, depth())
    }

    @Test
    fun videoPlaysUntilItLandsOnPhone() = videoPlaysUntilItLands()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun videoPlaysUntilItLandsOnFoldable() = videoPlaysUntilItLands()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun videoPlaysUntilItLandsOnTablet() = videoPlaysUntilItLands()

    /** One pause, when it lands: none as the viewer closes. */
    private fun videoPlaysUntilItLands() {
        start()
        open("p0", "red", video = true)
        back()
        frames(SETTLE)
        // The thumbnail rests on the video's frame, which is the picture to look for.
        val home = picture()
        open("p0", "red", video = true)
        engine.log.clear()
        back()
        var frame = 0
        while (phase != FlightPhase.Landed && frame < SETTLE) {
            assertEquals(emptyList(), engine.log.toList(), "frame $frame")
            frames(1)
            frame++
        }
        assertEquals(FlightPhase.Landed, phase)
        assertHome(home)
        frames(SETTLE)
        assertTrue(engine.log.none { it == "red play" }, "${engine.log}")
        assertEquals("red pause", engine.log.first())
        assertEquals("red retire", engine.log.last())
    }

    /** Media lands by its own place: another one taking off meanwhile doesn't keep it in the air. */
    @Test
    fun landsWhileAnotherOpens() {
        start()
        open("p0", "red", video = true)
        back()
        frames(SETTLE)
        val home = picture()
        for (wait in listOf(3, 12, 20)) {
            open("p0", "red", video = true)
            val first = flight!!
            back()
            frames(wait)
            engine.log.clear()
            open("p1", "green", video = true, settle = false)
            var frame = 0
            while ("red pause" !in engine.log && frame < SETTLE) {
                frames(1)
                frame++
            }
            assertEquals(FlightPhase.Landed, first.phase)
            assertHome(home)
            assertTrue(frame <= LANDS_WITHIN, "opened $wait frames into the landing, paused after $frame")
            frames(SETTLE)
            assertTrue("green pause" !in engine.log, "${engine.log}")
            assertEquals(FlightPhase.Open, phase)
            back()
            frames(SETTLE)
        }
    }

    @Test
    fun fadesWhereItIsWhenItsScreenLeavesOnPhone() = fadesWhereItIs { act { navigator.goTo(PostScreen(EMPTY)) } }

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun fadesWhereItIsWhenItsScreenLeavesOnFoldable() = fadesWhereItIs { act { navigator.goTo(PostScreen(EMPTY)) } }

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun fadesWhereItIsWhenItsScreenLeavesOnTablet() = fadesWhereItIs { act { navigator.goTo(PostScreen(EMPTY)) } }

    @Test
    fun fadesWhereItIsWhenAnotherOpensOnPhone() = fadesWhereItIs { open("p1", "green", video = true, frames = 0) }

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun fadesWhereItIsWhenAnotherOpensOnFoldable() = fadesWhereItIs { open("p1", "green", video = true, frames = 0) }

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun fadesWhereItIsWhenAnotherOpensOnTablet() = fadesWhereItIs { open("p1", "green", video = true, frames = 0) }

    /** Media without a thumbnail opens just the same. */
    @Test
    fun fadesWhereItIsWhenOneFromNowhereOpens() = fadesWhereItIs { open(null, "green", frames = 0) }

    /** Its row goes from the list (hidden, filtered, scrolled away). */
    @Test
    fun fadesWhereItIsWhenItsRowGoes() = fadesWhereItIs { act { firstRow = false } }

    /** Something takes the place away that the media is landing on: it ends in the air, and never jumps. */
    private fun fadesWhereItIs(interrupt: () -> Unit) {
        start()
        open("p0", "red", video = true)
        back()
        frames(SETTLE)
        thumbnail = picture()
        open("p0", "red", video = true)
        val first = flight!!
        back()
        frames(6)
        val at = assertNotNull(picture())
        engine.log.clear()
        assertFades(at, interrupt)
        assertEquals(FlightPhase.Landed, first.phase)
        frames(SETTLE)
        assertTrue("red pause" in engine.log && "red play" !in engine.log, "${engine.log}")
        assertEquals("red retire", engine.log.last { "red" in it })
    }

    /** Navigation goes on as usual after a flight was cut short, also for the same media. */
    @Test
    fun fliesAgainAfterEndingInTheAir() {
        start()
        open("p0", "red", video = true)
        back()
        frames(SETTLE)
        val home = picture()
        open("p0", "red", video = true)
        back()
        frames(6)
        open("p1", "green", video = true, settle = false)
        frames(6)
        back()
        frames(2)
        open("p0", "red", video = true)
        assertEquals(FlightPhase.Open, phase)
        back()
        frames(6)
        assertTrue(assertNotNull(picture()).width > home!!.width * 1.1f, "it flies")
        frames(SETTLE)
        assertHome(home)
    }

    /** The tapped thumbnail opens its media again while it's landing there: the same media turns around. */
    @Test
    fun opensAgainWhileLanding() {
        start()
        open("p0", "red", video = true)
        back()
        frames(6)
        var last = assertNotNull(picture())
        open("p0", "red", video = true, frames = 0)
        repeat(20) {
            frames(1)
            val now = assertNotNull(picture())
            assertTrue(abs(now.center.y - last.center.y) < root.height / 6f, "jumped from $last to $now")
            last = now
        }
        frames(SETTLE)
        assertEquals(FlightPhase.Open, phase)
    }

    @Test
    fun closesWithoutItsRowOnPhone() = closesWithoutItsRow()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun closesWithoutItsRowOnFoldable() = closesWithoutItsRow()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun closesWithoutItsRowOnTablet() = closesWithoutItsRow()

    /** The thumbnail went while the viewer was open: the media shrinks and fades in place, however it's closed. */
    private fun closesWithoutItsRow() {
        start()
        for (video in listOf(false, true)) {
            for (close in listOf(::back, ::flick)) {
                act { firstRow = true }
                frames(SETTLE)
                open("p0", "red", video)
                act { firstRow = false }
                frames(3)
                val full = assertNotNull(picture())
                if (close == ::back) assertFades(full, close) else close()
                frames(SETTLE)
                assertEquals(1, depth())
            }
        }
    }

    /** The same under a back swipe, which can still be given up. */
    @Test
    fun backSwipeWithoutItsRow() {
        start()
        open("p0", "red", video = true)
        act { firstRow = false }
        frames(3)
        val full = assertNotNull(picture())
        val back = compose.activity.onBackPressedDispatcher
        act { back.dispatchOnBackStarted(event(0f)) }
        for (progress in listOf(0.3f, 0.5f)) {
            act { back.dispatchOnBackProgressed(event(progress)) }
            frames(3)
        }
        assertEquals(FlightPhase.Held, phase)
        assertEquals(0f, redAround(Rect(full.left, full.top, full.left + full.width / 40, full.bottom)), "it doesn't shrink")
        assertTrue(redAround(full) > 0f, "it's gone")
        act { back.dispatchOnBackCancelled() }
        frames(SETTLE)
        assertEquals(full, picture())
        assertEquals(FlightPhase.Open, phase)
        assertFades(full, ::back)
    }

    /** After [cut], the media last seen at [from] shrinks and fades there over a few frames. */
    private fun assertFades(from: Rect, cut: () -> Unit) {
        val before = redAround(from)
        cut()
        val film = List(ENDS_WITHIN) {
            frames(1)
            redAround(from) / before
        }
        assertTrue(film.first() > 0.5f, "gone at once: $film")
        assertTrue(film.zipWithNext().all { (one, next) -> next <= one + 0.05f }, "comes back: $film")
        assertTrue(film.count { it in 0.02f..0.95f } >= 3, "doesn't fade: $film")
        assertTrue(film.last() < 0.02f, "still there: $film")
    }

    private val root get() = compose.onRoot().fetchSemanticsNode().size

    /** How much red there is in [area], whatever it's fading over, but for the first thumbnail. */
    private fun redAround(area: Rect): Float {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        var red = 0f
        for (y in area.top.toInt() until area.bottom.toInt() step PIXEL_STEP) for (x in area.left.toInt() until area.right.toInt() step PIXEL_STEP) {
            if (thumbnail?.inflate(2f)?.contains(Offset(x.toFloat(), y.toFloat())) == true) continue
            red += pixels[x, y].let { it.red - maxOf(it.green, it.blue) }.coerceAtLeast(0f)
        }
        return red
    }

    private fun start() {
        compose.mainClock.autoAdvance = false
        val circuit = Circuit.Builder()
            .addPresenter<PostScreen, PageState> { screen, _, _ -> presenterOf { PageState(screen.postId == EMPTY) } }
            .addUi<PostScreen, PageState> { state, modifier -> if (state.isEmpty) Box(modifier.fillMaxSize().background(Color.White)) else Rows(modifier) }
            .addPresenter<MediaViewerScreen, MediaViewerState> { screen, navigator, _ ->
                presenterOf {
                    MediaViewerState(
                        items = screen.items,
                        startIndex = 0,
                        isSaving = false,
                        hasComments = false,
                        message = null,
                        sharedKey = screen.postId?.let { PostMediaKey(it) },
                        playback = ViewerPlayback(showControls = false),
                        eventSink = { if (it == MediaViewerEvent.Dismiss) navigator.pop() },
                    )
                }
            }
            .addUi<MediaViewerScreen, MediaViewerState> { state, modifier ->
                val current = LocalMediaFlight.current
                remember(current) { flight = current }
                MediaViewerUi(state, modifier)
            }
            .build()
        compose.setContent {
            OrbitSurface(dark = false, pureBlack = false) {
                ProvideNavigationBackDispatcher {
                    CircuitCompositionLocals(circuit) {
                        CompositionLocalProvider(LocalSharedVideoPlayers provides players, LocalRotationRequests provides rotation) {
                            OrbitSharedElementLayout {
                                val stack = rememberSaveableNavStack(PostScreen("root"))
                                navigator = rememberCircuitNavigator(stack, onRootPop = {}, enableBackHandler = false)
                                SideEffect { depth = { stack.size } }
                                val decoration = remember { OverlayNavDecoration(AnimatedNavDecoration(emptyMap(), NavigatorDefaults.DefaultDecoratorFactory)) }
                                NavigableCircuitContent(navigator = navigator, navStack = stack, decoration = decoration)
                            }
                        }
                    }
                }
            }
        }
        frames(SETTLE)
    }

    /** Two thumbnails with a video each, on a light page. */
    @Composable
    private fun Rows(modifier: Modifier) {
        LazyColumn(modifier.fillMaxSize().background(Color.White)) {
            items(if (firstRow) listOf(0, 1) else listOf(1), key = { it }) { index ->
                Box(Modifier.fillMaxWidth().height(260.dp).padding(16.dp)) {
                    Box(
                        Modifier
                            .size(160.dp, 90.dp)
                            .orbitSharedElement(PostMediaKey("p$index"))
                            .background(Color.LightGray)
                            .videoInFlight(VideoSource(if (index == 0) RED else GREEN)),
                    )
                }
            }
        }
    }

    private fun open(id: String?, name: String, video: Boolean = false, settle: Boolean = true, frames: Int = if (settle) SETTLE else 1) {
        val url = if (!video) "https://i/$name.png" else if (name == "red") RED else GREEN
        act { navigator.goTo(MediaViewerScreen(listOf(MediaItem(url, video, 1600, 900)), postId = id, fromPostMedia = id != null)) }
        frames(frames)
    }

    private fun go(screen: PostScreen) {
        act { navigator.goTo(screen) }
        frames(SETTLE)
    }

    private fun back() = act { compose.activity.onBackPressedDispatcher.onBackPressed() }

    private var isTouching = false

    /** Down and away; goes on from [dragALittle] if a finger is still there. */
    private fun flick() {
        compose.onRoot().performTouchInput {
            if (!isTouching) down(center)
            repeat(6) { moveBy(Offset(0f, 90f), delayMillis = 8) }
            up()
        }
        isTouching = false
    }

    private fun letGo() {
        if (isTouching) compose.onRoot().performTouchInput { up() }
        isTouching = false
    }

    private fun dragALittle() {
        isTouching = true
        compose.onRoot().performTouchInput {
            down(center)
            repeat(4) { moveBy(Offset(0f, 30f)) }
        }
    }

    private fun act(block: () -> Unit) = compose.runOnUiThread {
        block()
        Snapshot.sendApplyNotifications()
    }

    private fun frames(count: Int) = repeat(count) {
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    private fun event(progress: Float) = BackEventCompat(0f, 500f, progress, BackEventCompat.EDGE_LEFT)

    private val darkIcons get() = compose.activity.window.let { WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightStatusBars }

    /** The red picture is at rest in its thumbnail, whose place was [home]. */
    private fun assertHome(home: Rect?) {
        val at = picture()
        assertNotNull(home)
        assertNotNull(at)
        val off = maxOf(abs(at.left - home.left), abs(at.top - home.top), abs(at.right - home.right), abs(at.bottom - home.bottom))
        assertTrue(off <= PIXEL_STEP, "landed at $at, not $home")
    }

    /** Where the red picture is, in pixels. */
    private fun picture(): Rect? {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        var found: Rect? = null
        for (y in 0 until pixels.height step PIXEL_STEP) for (x in 0 until pixels.width step PIXEL_STEP) {
            val color = pixels[x, y]
            if (color.red < 0.4f || color.green > 0.1f || color.blue > 0.1f) continue
            val at = Rect(Offset(x.toFloat(), y.toFloat()), Size(1f, 1f))
            found = found?.let { Rect(minOf(it.left, at.left), minOf(it.top, at.top), maxOf(it.right, at.right), maxOf(it.bottom, at.bottom)) } ?: at
        }
        return found
    }

    private data class PageState(val isEmpty: Boolean) : CircuitUiState

    private companion object {
        const val RED = "https://v/red.mp4"
        const val GREEN = "https://v/green.mp4"

        /** The post whose page has no thumbnails. */
        const val EMPTY = "empty"

        /** Frames in which media that can't land is gone. */
        const val ENDS_WITHIN = 24

        /** Frames after which everything rests. */
        const val SETTLE = 90
        const val LANDS_WITHIN = 40

        /** Pixels between the ones looked at. */
        const val PIXEL_STEP = 3
    }
}

/** Stand-in players that say when they play, pause and are let go. */
private class LogEngine : VideoEngine {
    val log = mutableListOf<String>()

    override fun createPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer {
        val name = if ("red" in source.key) "red" else "green"
        return LogPlayer(if (name == "red") Color.Red else Color.Green) { log += "$name $it" }
    }

    override fun preload(source: VideoSource, startPositionMs: Long) = VideoPreload.None
}

private class LogPlayer(private val color: Color, private val say: (String) -> Unit) : VideoPlayer() {
    init {
        aspectRatio = 16f / 9f
    }

    @Composable
    override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) {
        LaunchedEffect(Unit) { onDrawingChange(true) }
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = { Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(color)) })
    }

    override fun captureFrame(): ImageBitmap =
        Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888).apply { eraseColor(color.toArgb()) }.asImageBitmap()

    override fun retire(onLastFrame: (ImageBitmap?) -> Unit) {
        say("retire")
        super.retire(onLastFrame)
    }

    override fun play() {
        isPlaying = true
        say("play")
    }

    override fun pause() {
        isPlaying = false
        say("pause")
    }

    override fun updateMuted(muted: Boolean) = Unit
    override fun seekTo(positionMs: Long) = Unit
    override fun updateSpeed(speed: Float) = Unit
    override fun updateLoop(loop: Boolean) = Unit
    override fun refresh() = Unit
    override fun release() = Unit
}
