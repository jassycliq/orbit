package com.jassycliq.orbit.feature.media

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.goldenPath
import com.jassycliq.orbit.feature.media.screen.MediaItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The "2 / 5" of an album in the viewer. */
class PageCountScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsWithTheControls() {
        start(showControls = true)
        assertEquals(1, counts(1))
        compose.onRoot().captureRoboImage(goldenPath("media_viewer_album_controls"))
    }

    /** With the controls hidden, a swipe brings up only the count, which goes again soon after. */
    @Test
    fun showsWhileSwiping() {
        start(showControls = false)
        assertEquals(0, counts(1))
        compose.onRoot().performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(-width * 0.07f, 0f)) }
        }
        compose.mainClock.advanceTimeBy(300)
        assertEquals("the count follows the finger", 1, counts(2))
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(1, counts(2))
        compose.onRoot().captureRoboImage(goldenPath("media_viewer_album_swiped"))
        compose.mainClock.advanceTimeBy(3_000)
        assertEquals(0, counts(2))
    }

    @Test
    fun oneItemHasNoCount() {
        start(showControls = true, items = 1)
        assertEquals(0, counts(1, of = 1))
    }

    private fun counts(page: Int, of: Int = ITEMS) = compose.onAllNodesWithContentDescription("$page of $of").fetchSemanticsNodes().size

    private fun start(showControls: Boolean, items: Int = ITEMS) {
        compose.mainClock.autoAdvance = false
        val state = MediaViewerState(
            items = List(items) { MediaItem("https://i.example.com/$it.png", isVideo = false, width = 1200, height = 1600) },
            startIndex = 0,
            hasComments = true,
            isSaving = false,
            message = null,
            playback = ViewerPlayback(showControls = showControls),
            eventSink = {},
        )
        compose.setContent(composable = { OrbitSurface(dark = true, pureBlack = false, fontScale = 1f, content = { MediaViewerUi(state) }) })
        compose.mainClock.advanceTimeBy(1_500)
    }

    private companion object {
        const val ITEMS = 5
    }
}
