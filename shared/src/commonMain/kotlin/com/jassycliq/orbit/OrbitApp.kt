package com.jassycliq.orbit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.request.crossfade
import com.jassycliq.orbit.core.coroutines.LocalOrbitDispatchers
import com.jassycliq.orbit.core.designsystem.components.LocalLongSwipeTrigger
import com.jassycliq.orbit.core.designsystem.components.LocalWindowAdaptiveInfo
import com.jassycliq.orbit.core.designsystem.components.windowSizeClassFor
import com.jassycliq.orbit.core.designsystem.theme.OrbitTheme
import com.jassycliq.orbit.core.media.SmartRotationLock
import com.jassycliq.orbit.core.media.rememberLinkHandoff
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.ThemeMode
import com.jassycliq.orbit.di.AppGraph
import com.jassycliq.orbit.feature.home.screen.HomeScreen
import com.slack.circuit.runtime.screen.Screen

/**
 * Root composable shared by Android and desktop. [root] is the first screen (the tab shell, or a deep
 * link's destination) and [onRootPop] closes the host when that root is popped.
 */
@Composable
fun OrbitApp(graph: AppGraph, root: Screen = HomeScreen, onRootPop: () -> Unit = {}) {
    setSingletonImageLoaderFactory { context -> ImageLoader.Builder(context).crossfade(true).build() }
    val appearance by graph.settings.appearance.collectAsState(AppearanceSettings())
    val dark = when (appearance.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    SmartRotationLock(appearance.smartRotationLock)
    OrbitTheme(darkTheme = dark, dynamicColor = appearance.dynamicColor, pureBlack = appearance.pureBlack) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // Window size from the root constraints (tracks desktop resizes too), posture from the platform
            // (fold/hinge awareness on foldables).
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val info = WindowAdaptiveInfo(windowSizeClassFor(maxWidth, maxHeight), currentWindowAdaptiveInfoV2().windowPosture)
                // YouTube links honor "Open videos in YouTube app" wherever a screen opens a link.
                val links = rememberLinkHandoff(appearance.openYouTubeInApp, LocalUriHandler.current)
                CompositionLocalProvider(
                    LocalWindowAdaptiveInfo provides info,
                    LocalLongSwipeTrigger provides appearance.longSwipeTrigger,
                    LocalUriHandler provides links,
                    LocalOrbitDispatchers provides graph.dispatchers,
                ) {
                    graph.navHost(root = root, onRootPop = onRootPop)
                }
            }
        }
    }
}
