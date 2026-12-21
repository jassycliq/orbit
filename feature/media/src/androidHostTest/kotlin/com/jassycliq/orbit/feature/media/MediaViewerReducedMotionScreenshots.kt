package com.jassycliq.orbit.feature.media

import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.jassycliq.orbit.core.screenshots.NoMotion
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshotFramesAfter
import com.jassycliq.orbit.feature.media.screen.MediaItem
import org.junit.Rule
import org.junit.Test

/**
 * The media viewer with "Remove animations" on (design/MOTION_AUDIT.md M25): a tap hides the chrome
 * completely within two frames instead of fading and sliding it away.
 */
class MediaViewerReducedMotionScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule(ComposeUiTestConfig(effectContext = NoMotion))

    private val viewer = MediaViewerState(
        items = listOf(
            MediaItem("https://i.redd.it/one.png", isVideo = false, width = 1600, height = 900, posterUrl = "https://preview.redd.it/one.png"),
            MediaItem("https://i.redd.it/two.png", isVideo = false, width = 1600, height = 900, posterUrl = "https://preview.redd.it/two.png"),
        ),
        startIndex = 0,
        hasComments = true,
        isSaving = false,
        message = null,
        playback = ViewerPlayback(),
        eventSink = {},
    )

    @Test
    fun tapHidesChromeAtOnce() {
        compose.snapshotFramesAfter(
            name = "media_viewer_reduced_motion_chrome_hidden",
            toggle = null,
            dark = true,
            beforeFlip = {
                onNodeWithContentDescription("Close").assertExists()
                onRoot().performTouchInput { click(center) }
                // A single tap is only a tap once the double-tap window has passed.
                mainClock.advanceTimeBy(DOUBLE_TAP_WINDOW_MS)
            },
            content = { MediaViewerUi(viewer) },
        )
        compose.onNodeWithContentDescription("Close").assertDoesNotExist()
    }

    private companion object {
        const val DOUBLE_TAP_WINDOW_MS = 301L
    }
}
