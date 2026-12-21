package com.jassycliq.orbit.screenshots

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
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
 * constraints) and records or verifies `src/test/screenshots/<name>.png`, depending on the Gradle task.
 */
fun snapshot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
    captureRoboImage(filePath = "src/test/screenshots/$name.png") {
        // Orbit's own palette (design/orbit.tokens.json), not Robolectric's stock Material You colors,
        // so the goldens catch token changes.
        OrbitTheme(darkTheme = dark, dynamicColor = false) {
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
}
