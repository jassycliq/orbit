package com.jassycliq.orbit.core.screenshots

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.runWithRoborazziComposeActivity
import com.github.takahirom.roborazzi.setRoborazziContent
import java.util.concurrent.TimeUnit
import org.robolectric.shadows.ShadowLooper
import com.jassycliq.orbit.core.designsystem.components.LocalWindowAdaptiveInfo
import com.jassycliq.orbit.core.designsystem.components.windowSizeClassFor
import com.jassycliq.orbit.core.designsystem.theme.OrbitTheme
import com.jassycliq.orbit.core.model.CommentsTheme

/** Device qualifiers for `@Config(qualifiers = ...)`. [ScreenshotTest] defaults to the phone. */
object Devices {
    const val PHONE = "w411dp-h891dp-normal-long-notround-any-420dpi-keyshidden-nonav"
    const val FOLDABLE = "w673dp-h841dp-large-notlong-notround-any-420dpi-keyshidden-nonav"
    const val TABLET = "w1280dp-h800dp-xlarge-long-notround-any-xhdpi-keyshidden-nonav"
}

/**
 * Renders [content] the way `OrbitApp` does (theme, background surface, window size class from the root
 * constraints) and records or verifies `src/androidHostTest/screenshots/<name>.png`, depending on the Gradle task.
 */
fun snapshot(
    name: String,
    dark: Boolean = false,
    pureBlack: Boolean = false,
    commentsTheme: CommentsTheme = CommentsTheme.Spectrum,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    captureRoboImage(filePath = goldenPath(name)) {
        OrbitSurface(dark, pureBlack, commentsTheme, fontScale, content)
    }
}

/** The largest Android font size (200%, Settings › Display › Font size at its maximum). */
const val LARGEST_FONT_SCALE = 2f

/**
 * Like [snapshot], but captures the whole screen, windows included, for content that opens its own window
 * (bottom sheets, dialogs) on top of [content].
 */
fun screenSnapshot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
    runWithRoborazziComposeActivity(RoborazziComposeOptions.Builder().build(), { OrbitSurface(dark, pureBlack = false, content = content) }) { scenario, root ->
        scenario.setRoborazziContent(root)
        // Let the sheet's enter animation settle before the capture.
        ShadowLooper.idleMainLooper(SETTLE_MS, TimeUnit.MILLISECONDS)
        captureScreenRoboImage(goldenPath(name))
    }
}

private const val SETTLE_MS = 2_000L

/** Where a module's golden for [name] lives (relative to the module, which is the test working directory). */
fun goldenPath(name: String): String = "src/androidHostTest/screenshots/$name.png"

/**
 * The app's theme, background and window size class around [content], for tests that set content themselves.
 * [fontScale] stands in for the system font size. It scales every size linearly, which is harsher than
 * Android 14+'s nonlinear curve (big text grows less there), so a layout that holds here holds on a device.
 */
@Composable
fun OrbitSurface(
    dark: Boolean,
    pureBlack: Boolean,
    commentsTheme: CommentsTheme = CommentsTheme.Spectrum,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    // Orbit's own palette (design/orbit.tokens.json), not Robolectric's stock Material You colors,
    // so the goldens catch token changes.
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        OrbitThemedSurface(dark, pureBlack, commentsTheme, content)
    }
}

@Composable
private fun OrbitThemedSurface(dark: Boolean, pureBlack: Boolean, commentsTheme: CommentsTheme, content: @Composable () -> Unit) {
    OrbitTheme(darkTheme = dark, dynamicColor = false, pureBlack = pureBlack, commentsTheme = commentsTheme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val info = WindowAdaptiveInfo(windowSizeClassFor(maxWidth, maxHeight), Posture())
                CompositionLocalProvider(LocalWindowAdaptiveInfo provides info) {
                    content()
                }
            }
        }
    }
}
