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

/** Device qualifiers for `@Config(qualifiers = ...)`. [ScreenshotTest] defaults to the phone. */
object Devices {
    const val PHONE = "w411dp-h891dp-normal-long-notround-any-420dpi-keyshidden-nonav"
    const val TABLET = "w1280dp-h800dp-xlarge-long-notround-any-xhdpi-keyshidden-nonav"
}

/**
 * Renders [content] the way `OrbitApp` does (theme, background surface, window size class from the root
 * constraints) and records or verifies `src/androidHostTest/screenshots/<name>.png`, depending on the Gradle task.
 */
fun snapshot(name: String, dark: Boolean = false, pureBlack: Boolean = false, content: @Composable () -> Unit) {
    captureRoboImage(filePath = goldenPath(name)) {
        OrbitSurface(dark, pureBlack, content)
    }
}

/**
 * Like [snapshot], but captures the whole screen, windows included, for content that opens its own window
 * (bottom sheets, dialogs) on top of [content].
 */
fun screenSnapshot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
    runWithRoborazziComposeActivity(RoborazziComposeOptions.Builder().build(), { OrbitSurface(dark, pureBlack = false, content) }) { scenario, root ->
        scenario.setRoborazziContent(root)
        // Let the sheet's enter animation settle before the capture.
        ShadowLooper.idleMainLooper(SETTLE_MS, TimeUnit.MILLISECONDS)
        captureScreenRoboImage(goldenPath(name))
    }
}

private const val SETTLE_MS = 2_000L

/** Where a module's golden for [name] lives (relative to the module, which is the test working directory). */
fun goldenPath(name: String): String = "src/androidHostTest/screenshots/$name.png"

@Composable
/** The app's theme, background and window size class around [content], for tests that set content themselves. */
fun OrbitSurface(dark: Boolean, pureBlack: Boolean, content: @Composable () -> Unit) {
    // Orbit's own palette (design/orbit.tokens.json), not Robolectric's stock Material You colors,
    // so the goldens catch token changes.
    OrbitTheme(darkTheme = dark, dynamicColor = false, pureBlack = pureBlack) {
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
