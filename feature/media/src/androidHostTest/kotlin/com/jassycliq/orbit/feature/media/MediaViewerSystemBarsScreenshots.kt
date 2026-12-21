package com.jassycliq.orbit.feature.media

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.view.WindowCompat
import com.jassycliq.orbit.core.designsystem.theme.OrbitTheme
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.feature.media.screen.MediaItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The viewer's black backdrop gets light bar icons even in the light theme, and closing it hands them back.
 * Named <Thing>Screenshots so the androidHostTest run (and CI) picks it up.
 */
class MediaViewerSystemBarsScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val viewer = MediaViewerState(
        items = listOf(MediaItem("https://i.redd.it/one.png", isVideo = false, width = 1600, height = 900, posterUrl = null)),
        startIndex = 0,
        hasComments = false,
        isSaving = false,
        message = null,
        playback = ViewerPlayback(),
        eventSink = {},
    )

    private val darkIcons: Boolean
        get() = compose.activity.window.let { WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightStatusBars }

    @Test
    fun lightIconsOverViewerInLightTheme() {
        var open by mutableStateOf(true)
        compose.setContent(composable = { OrbitTheme(darkTheme = false, dynamicColor = false, content = { if (open) MediaViewerUi(viewer) }) })
        compose.waitForIdle()
        assertFalse(darkIcons)
        open = false
        compose.waitForIdle()
        assertTrue(darkIcons)
    }
}
