package com.jassycliq.orbit.feature.app

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.keyboard.KeyCommandDispatcher
import com.jassycliq.orbit.core.keyboard.KeyCommandHandler
import com.jassycliq.orbit.core.keyboard.LocalKeyCommands
import com.jassycliq.orbit.core.keyboard.NestedKeyCommands
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.components.orbitSharedElement
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.navigation.OrbitBackHandler
import com.jassycliq.orbit.core.navigation.ProvideNavigationBackDispatcher
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.goldenPath
import com.jassycliq.orbit.feature.home.screen.HomeScreen
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.LocalRecordLifecycle
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.NavigatorDefaults
import com.slack.circuit.foundation.RecordLifecycle
import com.slack.circuit.foundation.animation.AnimatedNavDecoration
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.ExperimentalCircuitApi
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.presenterOf
import com.slack.circuit.runtime.screen.Screen
import com.jassycliq.orbit.core.designsystem.components.OrbitSharedElementLayout
import com.jassycliq.orbit.core.designsystem.components.scaffoldPadding
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * The media viewer as an overlay ([OverlayNavDecoration]): the screen it opens over stays composed, so a
 * drag-down shows that screen (minus the thumbnail, which is in the viewer) and closing is one flight home
 * from wherever the drag left the media. A back swipe scrubs that same flight instead of shrinking the viewer.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalCircuitApi::class)
class OverlayNavigationScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navigator: Navigator

    /** How far the viewer's media has been dragged down, as a fraction of the screen. */
    private val drag = mutableFloatStateOf(0f)

    private var listSwipes = 0
    private var listTaps = 0

    /** Back presses the screen underneath handled; [listBackHandler] composes its handler (a tab's, late). */
    private var listBacks = 0
    private val listBackHandler = mutableStateOf(false)

    private val keys = KeyCommandDispatcher()
    private var listKeys = 0
    private var viewerKeys = 0

    /** The list sits above a bottom bar, its thumbnail cut off by the bar's top edge. */
    private var withBar = false

    /** The list scrolls under a top bar that does this; null for no bar. */
    private var topBarScroll: OrbitTopBarScroll? = null
    private var mediaColor = 0
    private var viewerSwipes = 0

    @Test
    fun screenStaysUnderViewer() {
        start()
        open()
        compose.onNodeWithText(VIEWER_LABEL).assertExists()
        compose.onNodeWithText(LIST_TITLE).assertExists()
        compose.onRoot().captureRoboImage(goldenPath("overlay_open"))
    }

    /** Dragged half way down: the list shows through the fading backdrop, its thumbnail gone. */
    @Test
    fun dragShowsScreenUnderneath() {
        start()
        open()
        compose.runOnIdle { drag.floatValue = 0.4f }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(goldenPath("overlay_drag_shows_screen"))
    }

    /** Released after the drag: the media is on its way from where the finger left it to the thumbnail. */
    @Test
    fun releaseFliesHomeFromDrag() {
        start()
        open()
        compose.runOnIdle { drag.floatValue = 0.4f }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { navigator.pop() }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(MID_FLIGHT_MS)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(goldenPath("overlay_release_flies_home"))
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        compose.onNodeWithText(VIEWER_LABEL).assertDoesNotExist()
    }

    /** Predictive back half way: the media is half way home, the viewer half faded, nothing shrunk. */
    @Test
    fun backSwipeScrubsFlight() {
        start()
        open()
        val back = compose.activity.onBackPressedDispatcher
        compose.runOnIdle {
            back.dispatchOnBackStarted(BackEventCompat(0f, 1_000f, 0f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(BackEventCompat(10f, 1_000f, 0.05f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(BackEventCompat(200f, 1_000f, 0.5f, BackEventCompat.EDGE_LEFT))
        }
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(goldenPath("overlay_back_swipe_half"))
        compose.runOnIdle { back.onBackPressed() }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        compose.onNodeWithText(VIEWER_LABEL).assertDoesNotExist()
        compose.onNodeWithText(LIST_TITLE).assertExists()
    }

    /**
     * Back swipe held half way, the media on its way home: the viewer is still on top and still takes the
     * swipe (Jose: the overlay respects every input while it settles); the screen underneath doesn't get it.
     */
    @Test
    fun viewerTakesSwipeWhileClosing() {
        start()
        open()
        val back = compose.activity.onBackPressedDispatcher
        compose.runOnIdle {
            back.dispatchOnBackStarted(BackEventCompat(0f, 1_000f, 0f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(BackEventCompat(10f, 1_000f, 0.05f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(BackEventCompat(200f, 1_000f, 0.5f, BackEventCompat.EDGE_LEFT))
        }
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        compose.waitForIdle()
        compose.mainClock.autoAdvance = true
        compose.onRoot().performTouchInput { swipeRight() }
        assertEquals(0, listSwipes)
        assertEquals(1, viewerSwipes)
    }

    /**
     * Closed (popped) and flying home: the leaving viewer is only drawing now, so a swipe goes to the screen
     * it lands on (Jose: swipes on Home were ignored while the media settled back).
     */
    @Test
    fun screenUnderneathTakesSwipeWhileViewerFliesHome() {
        start()
        open()
        compose.runOnIdle { navigator.pop() }
        repeat(2) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
        compose.onRoot().performTouchInput { swipeRight() }
        compose.onNodeWithText(VIEWER_LABEL).assertExists()
        assertEquals(1, listSwipes)
        assertEquals(0, viewerSwipes)
    }

    /**
     * A finger that comes down while the viewer flies home and is still down when it's gone: the screen underneath
     * keeps the gesture. Compose hangs what a touch hit off one chain, so anything of the viewer's in it took the
     * rest of the chain along when it left: a slow scroll stopped dead, a tap did nothing.
     */
    @Test
    fun gestureOutlivesViewerFlyingHome() = holdWhileViewerLands()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun gestureOutlivesViewerFlyingHomeFoldable() = holdWhileViewerLands()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun gestureOutlivesViewerFlyingHomeTablet() = holdWhileViewerLands()

    private fun holdWhileViewerLands() {
        start()
        landUnderFinger()
        compose.onRoot().performTouchInput { up() }
        compose.waitForIdle()
        assertEquals("tap", 1, listTaps)

        landUnderFinger()
        compose.onRoot().performTouchInput {
            repeat(SWIPE_FRAMES) { moveBy(Offset(viewConfiguration.touchSlop, 0f)) }
            up()
        }
        compose.waitForIdle()
        assertEquals("swipe", 1, listSwipes)
    }

    /**
     * Scrolling before the media has quite landed: it moves with the page under the finger. The top bar sliding away
     * used to count as a new place to fly to, so the media sprang after the page and lay over the text above it.
     */
    @Test
    fun landingMediaScrollsWithPage() = scrollWhileViewerLands()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun landingMediaScrollsWithPageFoldable() = scrollWhileViewerLands()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun landingMediaScrollsWithPageTablet() = scrollWhileViewerLands()

    private fun scrollWhileViewerLands() {
        topBarScroll = OrbitTopBarScroll.EnterAlways
        start()
        val gap = mediaTop() - titleTop()
        open()
        compose.runOnIdle { navigator.pop() }
        repeat(NEARLY_LANDED_FRAMES) { frame() }
        assertEquals("nearly landed", gap, mediaTop() - titleTop(), LANDING_PX)
        val from = titleTop()
        compose.onRoot().performTouchInput {
            down(center)
            moveBy(Offset(0f, -viewConfiguration.touchSlop))
        }
        val gaps = List(SWIPE_FRAMES) {
            compose.onRoot().performTouchInput { moveBy(Offset(0f, -SCROLL_STEP_PX)) }
            frame()
            compose.onNodeWithText(VIEWER_LABEL).assertExists()
            mediaTop() - titleTop()
        }
        compose.onRoot().performTouchInput { up() }
        assertTrue("the page scrolled", from - titleTop() > SCROLL_STEP_PX * SWIPE_FRAMES / 2)
        assertTrue("media stays $gap px below the title: $gaps", gaps.all { abs(it - gap) <= LANDING_PX })
    }

    /** A bar that stays put: landing media scrolled up to it goes under it, like the row it belongs to. */
    @Test
    fun landingMediaScrollsUnderTopBar() {
        topBarScroll = OrbitTopBarScroll.Pinned
        start()
        open()
        compose.runOnIdle { navigator.pop() }
        repeat(NEARLY_LANDED_FRAMES) { frame() }
        compose.onRoot().performTouchInput {
            down(center)
            moveBy(Offset(0f, -viewConfiguration.touchSlop))
        }
        repeat(SWIPE_FRAMES) { step ->
            compose.onRoot().performTouchInput { moveBy(Offset(0f, -SCROLL_STEP_PX)) }
            frame()
            compose.onNodeWithText(VIEWER_LABEL).assertExists()
            val bar = compose.onNodeWithTag(BAR_TAG).captureToImage().asAndroidBitmap()
            assertTrue("step $step: media over the bar", (0 until bar.height).none { bar.getPixel(bar.width / 2, it) == mediaColor })
        }
        compose.onRoot().performTouchInput { up() }
        assertTrue("the media reached the bar", titleTop() < 0f || mediaTop() <= compose.onNodeWithTag(BAR_TAG).fetchSemanticsNode().size.height)
    }

    private fun titleTop(): Float = compose.onNodeWithText(LIST_TITLE).fetchSemanticsNode().positionInRoot.y

    /** Opens the viewer, closes it, and puts a finger down mid-flight that stays put until the viewer is gone. */
    private fun landUnderFinger() {
        open()
        compose.runOnIdle { navigator.pop() }
        repeat(2) { frame() }
        compose.onRoot().performTouchInput { down(center) }
        compose.onNodeWithText(VIEWER_LABEL).assertExists()
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        compose.onNodeWithText(VIEWER_LABEL).assertDoesNotExist()
    }

    /** While the viewer shows, it keeps its touches from the screen underneath. */
    @Test
    fun viewerCoversScreenUnderneath() {
        start()
        open()
        compose.mainClock.autoAdvance = true
        compose.onRoot().performTouchInput { swipeRight() }
        assertEquals(0, listSwipes)
        assertEquals(1, viewerSwipes)
    }

    /**
     * The viewer's Comments button: the viewer closes and the post opens underneath at the same moment. The
     * media flies straight from the viewer into the post, in one motion; the list it was opened from is
     * leaving, so its media stays out of the landing (before, both claimed it: the flight never settled, and
     * on a phone the media stopped at the feed thumbnail before moving on into the post).
     */
    @Test
    fun closingOntoNewScreenFliesMediaThere() {
        start()
        open()
        compose.runOnIdle {
            navigator.pop()
            navigator.goTo(PostScreen)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(MID_FLIGHT_MS)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(goldenPath("overlay_close_onto_new_screen"))
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        compose.onNodeWithText(VIEWER_LABEL).assertDoesNotExist()
        compose.onNodeWithText(POST_TITLE).assertExists()
    }

    /**
     * Back while the media is still flying into the viewer closes the viewer, even though the screen
     * underneath registered a back handler of its own after the viewer opened (a tab composed later).
     */
    @Test
    fun backWhileOpeningClosesViewer() {
        start()
        compose.runOnIdle { navigator.goTo(VIEWER) }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.runOnIdle { listBackHandler.value = true }
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        compose.waitForIdle()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        assertEquals(0, listBacks)
        compose.onNodeWithText(VIEWER_LABEL).assertDoesNotExist()
    }

    /** Once the viewer has closed, the screen underneath takes back again. */
    @Test
    fun screenUnderneathTakesBackAfterViewerCloses() {
        start()
        compose.runOnIdle { listBackHandler.value = true }
        open()
        compose.runOnIdle { navigator.pop() }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(1, listBacks)
    }

    /** Escape (and every key command) goes to the viewer, not the deeper screen underneath it. */
    @Test
    fun viewerTakesKeysFromScreenUnderneath() {
        start()
        compose.runOnIdle { keys.dispatch(KeyCommand.Back) }
        assertEquals(1, listKeys)
        open()
        compose.runOnIdle { keys.dispatch(KeyCommand.Back) }
        assertEquals(1, listKeys)
        assertEquals(1, viewerKeys)
    }

    /**
     * Closing onto a thumbnail half under the bottom bar: the media slides under the bar on its way home
     * instead of flying over it and snapping behind it at the end.
     */
    @Test
    fun flightHomeStaysUnderBottomBar() {
        withBar = true
        start()
        open()
        compose.runOnIdle { navigator.pop() }
        var captured = false
        repeat(FLIGHT_FRAMES) { frame ->
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            // The viewer's backdrop fades over the bar, but the media never draws on it.
            val image = compose.onNodeWithTag(BAR_TAG).captureToImage().asAndroidBitmap()
            for (y in 0 until image.height step 4) {
                for (x in 0 until image.width step 16) {
                    assertNotEquals("frame $frame, bar pixel $x,$y", mediaColor, image.getPixel(x, y))
                }
            }
            if (frame == FLIGHT_FRAMES / 3 && !captured) {
                compose.onRoot().captureRoboImage(goldenPath("overlay_flight_under_bar"))
                captured = true
            }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        compose.onNodeWithText(VIEWER_LABEL).assertDoesNotExist()
    }

    /**
     * A back swipe that starts while the media is still flying open takes it from there: it stops opening,
     * follows the finger, and the release closes the viewer. The swipe used to wait for the opening to end.
     */
    @Test
    fun backSwipeWhileOpeningTurnsMediaAround() = swipeBackWhileOpening()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun backSwipeWhileOpeningTurnsMediaAroundFoldable() = swipeBackWhileOpening()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun backSwipeWhileOpeningTurnsMediaAroundTablet() = swipeBackWhileOpening()

    private fun swipeBackWhileOpening() {
        start()
        val home = mediaTop()
        compose.runOnIdle { navigator.goTo(VIEWER) }
        repeat(OPENING_FRAMES) { frame() }
        val caught = abs(mediaTop() - home)
        assertTrue("the media is on its way", caught > 0)
        val back = compose.activity.onBackPressedDispatcher
        compose.runOnUiThread { back.dispatchOnBackStarted(BackEventCompat(0f, 1_000f, 0f, BackEventCompat.EDGE_LEFT)) }
        val away = (1..SWIPE_FRAMES).map { step ->
            compose.runOnUiThread { back.dispatchOnBackProgressed(BackEventCompat(20f * step, 1_000f, 0.05f * step, BackEventCompat.EDGE_LEFT)) }
            frame()
            abs(mediaTop() - home)
        }
        // The first step can land after the opening's own frame.
        assertTrue("follows the finger home: $caught, then $away", away.drop(1).zipWithNext().all { (before, after) -> after <= before })
        assertTrue("the finger moved it: $away", away.last() < away[1])
        compose.runOnUiThread { back.onBackPressed() }
        repeat(CLOSING_FRAMES) { frame() }
        compose.onNodeWithText(VIEWER_LABEL).assertDoesNotExist()
        assertEquals(home, mediaTop())
    }

    /** Letting go of that swipe without going back: the viewer opens after all. */
    @Test
    fun backSwipeCancelledWhileOpeningOpensViewer() {
        start()
        compose.runOnIdle { navigator.goTo(VIEWER) }
        repeat(OPENING_FRAMES) { frame() }
        val back = compose.activity.onBackPressedDispatcher
        compose.runOnUiThread { back.dispatchOnBackStarted(BackEventCompat(0f, 1_000f, 0f, BackEventCompat.EDGE_LEFT)) }
        for (step in 1..SWIPE_FRAMES) {
            compose.runOnUiThread { back.dispatchOnBackProgressed(BackEventCompat(20f * step, 1_000f, 0.05f * step, BackEventCompat.EDGE_LEFT)) }
            frame()
        }
        compose.runOnUiThread { back.dispatchOnBackCancelled() }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        val reopened = mediaTop()
        compose.onNodeWithText(VIEWER_LABEL).assertExists()
        // The same place an undisturbed opening ends, and it still closes.
        compose.runOnIdle { navigator.pop() }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        open()
        assertEquals(mediaTop(), reopened)
    }

    /**
     * The back button half way in: the media turns around where it is, slowing down for at most a few frames
     * instead of finishing its way in.
     */
    @Test
    fun popWhileOpeningTurnsMediaAround() {
        start()
        val home = mediaTop()
        open()
        val whole = abs(mediaTop() - home)
        compose.runOnIdle { navigator.pop() }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()

        compose.runOnIdle { navigator.goTo(VIEWER) }
        repeat(OPENING_FRAMES + 2) { frame() }
        val caught = abs(mediaTop() - home)
        compose.runOnIdle { navigator.pop() }
        val away = (1..CLOSING_FRAMES).map { frame(); abs(mediaTop() - home) }
        assertTrue("turns around by the sixth frame: $caught of $whole, then $away", away[5] < away[4])
        assertTrue("goes little further in: $caught of $whole, then $away", away.max() < caught + whole / 4)
        compose.onNodeWithText(VIEWER_LABEL).assertDoesNotExist()
        assertEquals(home, mediaTop())
    }

    /** Dragging the media down while it's still opening, and letting go: it flies home from the finger. */
    @Test
    fun dragWhileOpeningFliesHome() {
        start()
        val home = mediaTop()
        compose.runOnIdle { navigator.goTo(VIEWER) }
        repeat(OPENING_FRAMES) { frame() }
        repeat(SWIPE_FRAMES) { step ->
            compose.runOnUiThread { drag.floatValue = 0.02f * (step + 1) }
            frame()
        }
        val released = mediaTop() - home
        compose.runOnIdle { navigator.pop() }
        val away = (1..CLOSING_FRAMES).map { frame(); mediaTop() - home }
        assertTrue("turns around by the sixth frame: $released, then $away", away[5] < released)
        compose.onNodeWithText(VIEWER_LABEL).assertDoesNotExist()
        assertEquals(home, mediaTop())
    }

    /** Opening the media again while it's still flying home. */
    @Test
    fun reopenWhileClosing() {
        start()
        open()
        val opened = mediaTop()
        compose.runOnIdle { navigator.pop() }
        repeat(OPENING_FRAMES) { frame() }
        compose.runOnIdle { navigator.goTo(VIEWER) }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
        compose.onNodeWithText(VIEWER_LABEL).assertExists()
        assertEquals(opened, mediaTop())
    }

    /** The media's top edge on screen, from the pixels: where it's drawn, in flight or at rest. */
    private fun mediaTop(): Int {
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        return (0 until image.height).first { image.getPixel(image.width / 2, it) == mediaColor }
    }

    private fun frame() {
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    /**
     * The media's corners go from the thumbnail's radius to the viewer's square ones over the whole flight, and
     * back on the way home (Jose: the corner cropping snapped; each end clipped the flight with its own shape).
     */
    @Test
    fun cornersRoundGraduallyInFlight() {
        start()
        val thumbnail = cornerRadius()
        compose.runOnIdle { navigator.goTo(VIEWER) }
        val opening = radiiInFlight()
        assertGradual("opening", from = thumbnail, to = 0f, radii = opening)
        compose.runOnIdle { navigator.pop() }
        val closing = radiiInFlight()
        assertGradual("closing", from = 0f, to = thumbnail, radii = closing)
    }

    /** The same after a drag: the flight starts square from wherever the finger left the media. */
    @Test
    fun cornersRoundGraduallyAfterDrag() {
        start()
        val thumbnail = cornerRadius()
        open()
        compose.runOnIdle { drag.floatValue = 0.2f }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { navigator.pop() }
        assertGradual("closing", from = 0f, to = thumbnail, radii = radiiInFlight())
    }

    private fun radiiInFlight(): List<Float> = List(FLIGHT_FRAMES) {
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        cornerRadius()
    }

    private fun assertGradual(flight: String, from: Float, to: Float, radii: List<Float>) {
        val steps = (listOf(from) + radii).zipWithNext { a, b -> abs(b - a) }
        val largest = abs(to - from) * MAX_CORNER_STEP
        assertTrue("$flight jumped by ${steps.max()} px (at most $largest): $radii", steps.max() <= largest)
        assertEquals("$flight ends: $radii", to, radii.last(), CORNER_NOISE_PX)
    }

    /** The top left corner radius of the media on screen in px, from the area its rounding leaves out. */
    private fun cornerRadius(): Float {
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        val center = image.width / 2
        val top = (0 until image.height).first { image.getPixel(center, it) == mediaColor }
        val middle = (top until image.height).first { it == image.height - 1 || image.getPixel(center, it + 1) != mediaColor }.let { (top + it) / 2 }
        val left = (0 until image.width).first { image.getPixel(it, middle) == mediaColor }
        val side = minOf(center - left, middle - top)
        var cut = 0
        for (y in 0 until side) for (x in 0 until side) if (image.getPixel(left + x, top + y) != mediaColor) cut++
        return sqrt(cut / (1f - PI.toFloat() / 4f))
    }

    private fun open() {
        compose.runOnIdle { navigator.goTo(VIEWER) }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
    }

    private fun start() {
        compose.mainClock.autoAdvance = false
        val circuit = Circuit.Builder()
            .addPresenter<HomeScreen, Ui> { _, _, _ -> presenterOf(body = { Ui }) }
            .addUi<HomeScreen, Ui>(content = { _, modifier -> ListScreen(modifier) })
            .addPresenter<MediaViewerScreen, Ui> { _, _, _ -> presenterOf(body = { Ui }) }
            .addUi<MediaViewerScreen, Ui>(content = { _, modifier -> ViewerScreen(modifier) })
            .addPresenter<PostScreen, Ui> { _, _, _ -> presenterOf(body = { Ui }) }
            .addUi<PostScreen, Ui>(content = { _, modifier -> PostScreenUi(modifier) })
            .build()
        compose.setContent {
            OrbitSurface(dark = false, pureBlack = false) {
                ProvideNavigationBackDispatcher {
                    CircuitCompositionLocals(circuit) {
                        CompositionLocalProvider(LocalKeyCommands provides keys) {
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
    }

    private data object Ui : CircuitUiState

    private object TabTopLifecycle : RecordLifecycle {
        override val isActive = true
        override val isVisible = true
    }

    @Composable
    private fun ListScreen(modifier: Modifier) {
        mediaColor = MaterialTheme.colorScheme.tertiary.toArgb()
        if (withBar) {
            Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                // A list clips its rows at its edge; the bar sits below that edge.
                Column(Modifier.weight(1f).fillMaxWidth().clipToBounds().padding(16.dp)) {
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .offset(y = 120.dp)
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.large)
                            .orbitSharedElement(MEDIA_KEY, MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                }
                Box(Modifier.testTag(BAR_TAG).fillMaxWidth().height(80.dp).background(MaterialTheme.colorScheme.surfaceContainer))
            }
            return
        }
        topBarScroll?.let { kind ->
            val scroll = rememberOrbitTopBarScroll(kind)
            OrbitScaffold(modifier, topBar = { OrbitTopBar("Bar", Modifier.testTag(BAR_TAG), scrollBehavior = scroll) }, scrollBehavior = scroll) { padding ->
                LazyColumn(Modifier.fillMaxSize().scaffoldPadding(padding)) {
                    item {
                        Text(LIST_TITLE)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .orbitSharedElement(MEDIA_KEY)
                                .background(MaterialTheme.colorScheme.tertiary),
                        )
                        Spacer(Modifier.height(2_000.dp))
                    }
                }
            }
            return
        }
        // The drag stands in for a tab's back swipe.
        val swipe = Modifier.pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { listSwipes++ }) { _, _ -> } }
            .pointerInput(Unit) { detectTapGestures(onTap = { listTaps++ }) }
        if (listBackHandler.value) OrbitBackHandler(enabled = true) { listBacks++ }
        // Like a tab's top screen: nested deeper than the viewer's handler, with its own (active) record lifecycle.
        CompositionLocalProvider(
            LocalRecordLifecycle provides TabTopLifecycle,
            content = { NestedKeyCommands(content = { KeyCommandHandler { listKeys++; true } }) },
        )
        Column(modifier.fillMaxSize().then(swipe).background(MaterialTheme.colorScheme.background).padding(16.dp)) {
            Text(LIST_TITLE, style = MaterialTheme.typography.displaySmall)
            Box(
                Modifier
                    .padding(top = 24.dp)
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.large)
                    .orbitSharedElement(MEDIA_KEY, MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.tertiary),
            )
            Text(BELOW_MEDIA, modifier = Modifier.padding(top = 16.dp))
        }
    }

    @Composable
    private fun PostScreenUi(modifier: Modifier) {
        Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp)) {
            Text(POST_TITLE, style = MaterialTheme.typography.headlineSmall)
            Box(
                Modifier
                    .padding(top = 120.dp)
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(MaterialTheme.shapes.large)
                    .orbitSharedElement(MEDIA_KEY, MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.tertiary),
            )
        }
    }

    /** The viewer's shape: a backdrop that fades with the drag and media that follows it. */
    @Composable
    private fun ViewerScreen(modifier: Modifier) {
        KeyCommandHandler { viewerKeys++; true }
        Box(
            modifier.fillMaxSize().pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { viewerSwipes++ }) { _, _ -> } }.drawBehind { drawRect(Color.Black, alpha = 1f - drag.floatValue * 1.5f) },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .offset { IntOffset(0, (drag.floatValue * DRAG_RANGE_PX).roundToInt()) }
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .orbitSharedElement(MEDIA_KEY)
                    .background(MaterialTheme.colorScheme.tertiary),
            )
            Text(VIEWER_LABEL, color = Color.White, modifier = Modifier.align(Alignment.BottomCenter).padding(32.dp))
        }
    }

    /** The screen the Comments button opens (the post), with the same media lower down and larger. */
    private data object PostScreen : Screen

    private companion object {
        const val POST_TITLE = "Post"
        val VIEWER = MediaViewerScreen(listOf(MediaItem("https://i.redd.it/m3e.png", isVideo = false, width = 1600, height = 900)))
        const val MEDIA_KEY = "media"
        const val LIST_TITLE = "Home"
        const val BELOW_MEDIA = "Posted in r/pics"
        const val VIEWER_LABEL = "Viewer"
        const val SETTLE_MS = 2_000L
        const val MID_FLIGHT_MS = 96L
        const val FRAMES_MS = 64L
        const val DRAG_RANGE_PX = 2_000f
        const val BAR_TAG = "bar"
        const val FLIGHT_FRAMES = 30

        /** Frames into the opening flight: under way, nowhere near done. */
        const val OPENING_FRAMES = 7
        const val SWIPE_FRAMES = 8

        /** Frames into the closing flight: the media looks landed, its spring is still running. */
        const val NEARLY_LANDED_FRAMES = 22
        const val LANDING_PX = 8f
        const val SCROLL_STEP_PX = 20f

        /** Enough for one closing flight to settle, not for the opening to finish first. */
        const val CLOSING_FRAMES = 60

        /** The most a corner may change in one frame, as a share of its whole change. */
        const val MAX_CORNER_STEP = 0.25f

        /** How far off antialiased edges put [cornerRadius] (a still 63 px corner reads 60 to 65). */
        const val CORNER_NOISE_PX = 6f
    }
}
