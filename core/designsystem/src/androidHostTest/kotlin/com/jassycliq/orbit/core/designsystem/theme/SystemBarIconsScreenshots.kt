package com.jassycliq.orbit.core.designsystem.theme

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.view.WindowCompat
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The system bar icons follow Orbit's theme setting, not the system's dark mode (Robolectric runs in light
 * mode, so a dark theme here is the reported bug: dark icons on a dark app), and a screen's own request on
 * top wins until it leaves. Named <Thing>Screenshots so the androidHostTest run (and CI) picks it up.
 */
class SystemBarIconsScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val lightIcons: Pair<Boolean, Boolean>
        get() {
            val window = compose.activity.window
            val bars = WindowCompat.getInsetsController(window, window.decorView)
            // Light *appearance* means dark icons, for a light background.
            return !bars.isAppearanceLightStatusBars to !bars.isAppearanceLightNavigationBars
        }

    @Test
    fun darkThemeGetsLightIconsWhileTheSystemIsLight() {
        compose.setContent(composable = { OrbitTheme(darkTheme = true, dynamicColor = false, content = {}) })
        compose.waitForIdle()
        assertEquals(true to true, lightIcons)
    }

    @Test
    fun pureBlackGetsLightIcons() {
        compose.setContent(composable = { OrbitTheme(darkTheme = true, dynamicColor = false, pureBlack = true, content = {}) })
        compose.waitForIdle()
        assertEquals(true to true, lightIcons)
    }

    @Test
    fun lightThemeGetsDarkIcons() {
        compose.setContent(composable = { OrbitTheme(darkTheme = false, dynamicColor = false, content = {}) })
        compose.waitForIdle()
        assertEquals(false to false, lightIcons)
    }

    @Test
    fun themeChangeSwitchesIcons() {
        var dark by mutableStateOf(false)
        compose.setContent(composable = { OrbitTheme(darkTheme = dark, dynamicColor = false, content = {}) })
        compose.waitForIdle()
        assertEquals(false to false, lightIcons)
        dark = true
        compose.waitForIdle()
        assertEquals(true to true, lightIcons)
    }

    @Test
    fun screenRequestWinsUntilItLeaves() {
        var viewerOpen by mutableStateOf(true)
        var dark by mutableStateOf(false)
        compose.setContent(
            composable = { OrbitTheme(darkTheme = dark, dynamicColor = false, content = { if (viewerOpen) SystemBarIcons(onDarkBackground = true) }) },
        )
        compose.waitForIdle()
        assertEquals(true to true, lightIcons)
        // A theme change underneath doesn't take the bars from the screen on top.
        dark = true
        compose.waitForIdle()
        dark = false
        compose.waitForIdle()
        assertEquals(true to true, lightIcons)
        viewerOpen = false
        compose.waitForIdle()
        assertEquals(false to false, lightIcons)
    }
}
