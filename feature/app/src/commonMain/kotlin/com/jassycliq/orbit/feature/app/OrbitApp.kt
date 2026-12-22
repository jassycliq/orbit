package com.jassycliq.orbit.feature.app

import com.jassycliq.orbit.core.designsystem.components.LocalFoldAnimation
import com.jassycliq.orbit.core.designsystem.components.LocalSwipeLayouts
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
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import coil3.ImageLoader
import com.jassycliq.orbit.core.mediacache.ImageDiskCache
import coil3.compose.setSingletonImageLoaderFactory
import coil3.request.crossfade
import com.jassycliq.orbit.core.coroutines.LocalOrbitDispatchers
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.designsystem.components.LocalLongSwipeTrigger
import com.jassycliq.orbit.core.designsystem.components.animatedImages
import com.jassycliq.orbit.core.designsystem.components.LocalSwipeSides
import com.jassycliq.orbit.core.designsystem.components.SwipeSides
import com.jassycliq.orbit.core.navigation.LocalNavigationGestures
import com.jassycliq.orbit.core.designsystem.components.LocalWindowAdaptiveInfo
import com.jassycliq.orbit.core.designsystem.components.windowSizeClassFor
import com.jassycliq.orbit.core.designsystem.theme.OrbitTheme
import com.jassycliq.orbit.core.media.HostedCovers
import com.jassycliq.orbit.core.media.LocalSharedVideoPlayers
import com.jassycliq.orbit.core.media.LocalRotationRequests
import com.jassycliq.orbit.core.media.SharedVideoPlayers
import com.jassycliq.orbit.core.media.RotationRequests
import com.jassycliq.orbit.core.media.SmartRotationLock
import com.jassycliq.orbit.core.media.VideoStillComponents
import com.jassycliq.orbit.core.media.rememberLinkHandoff
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.LinkOpener
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.settings.ThemeMode
import com.jassycliq.orbit.data.diagnostics.CrashReports
import com.jassycliq.orbit.data.update.AppUpdater
import com.jassycliq.orbit.core.permissions.Permissions
import com.jassycliq.orbit.feature.home.screen.HomeScreen
import com.slack.circuit.runtime.screen.Screen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Root composable shared by Android and desktop: theme, window info and app-wide locals around the nav
 * host. Platform entry points get it from the app graph and call it: [root] is the first screen (the tab
 * shell, or a deep link's destination) and [onRootPop] closes the host when that root is popped.
 */
@Inject
@SingleIn(AppScope::class)
class OrbitApp(
    private val settings: SettingsRepository,
    private val navHost: OrbitNavHost,
    private val dispatchers: OrbitDispatchers,
    private val videoPlayers: SharedVideoPlayers,
    private val rotationRequests: RotationRequests,
    private val updater: AppUpdater,
    private val crashes: CrashReports,
    private val appLock: AppLock,
    private val permissions: Permissions,
    private val imageDiskCache: ImageDiskCache,
    private val videoStills: VideoStillComponents,
    private val hostedCovers: HostedCovers,
) {
    @Composable
    operator fun invoke(root: Screen = HomeScreen, onRootPop: () -> Unit = {}) {
        // One image loader for every picture, GIF and poster, caching to disk within the media cache setting.
        setSingletonImageLoaderFactory { context ->
            ImageLoader.Builder(context)
                .crossfade(true)
                .diskCache(imageDiskCache)
                .components {
                    animatedImages()
                    videoStills.addTo(this)
                    add(hostedCovers)
                }
                .build()
        }
        val appearance by settings.appearance.collectAsState(AppearanceSettings())
        val dark = when (appearance.themeMode) {
            ThemeMode.System -> isSystemInDarkTheme()
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
        }
        // App-scoped media state from the graph: the rotation lock and the screens that lift it share one
        // RotationRequests, and every view of a video borrows its player from one SharedVideoPlayers.
        CompositionLocalProvider(LocalSharedVideoPlayers provides videoPlayers, LocalRotationRequests provides rotationRequests) {
            SmartRotationLock(appearance.smartRotationLock)
            OrbitTheme(
                darkTheme = dark,
                dynamicColor = appearance.dynamicColor,
                pureBlack = appearance.pureBlack,
                commentsTheme = appearance.commentsTheme,
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // Window size from the root constraints (tracks desktop resizes too), posture from the platform
                    // (fold/hinge awareness on foldables).
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val info = WindowAdaptiveInfo(windowSizeClassFor(maxWidth, maxHeight), currentWindowAdaptiveInfoV2().windowPosture)
                        // YouTube links honor "Open videos in YouTube app" wherever a screen opens a link.
                        // Other web links honor "Open links in"; an in-app tab is a short trip for the app lock.
                        val links = rememberLinkHandoff(
                            openYouTubeInApp = appearance.openYouTubeInApp,
                            inAppBrowser = appearance.openLinksIn == LinkOpener.InApp,
                            fallback = LocalUriHandler.current,
                            onInAppBrowser = appLock::expectShortTrip,
                        )
                        // Haptic Feedback off: every vote, swipe tick and long-press buzz goes through this local.
                        val haptics = if (appearance.hapticFeedback) LocalHapticFeedback.current else NoHaptics
                        CompositionLocalProvider(
                            LocalHapticFeedback provides haptics,
                            LocalWindowAdaptiveInfo provides info,
                            LocalLongSwipeTrigger provides appearance.longSwipeTrigger,
                            // Gestures › Posts, Comments, Inbox and Profile: each list's swipe slots.
                            LocalSwipeLayouts provides appearance.swipes,
                            // Gestures › Disable Left/Right Swipes and Disable Navigation Gestures.
                            LocalSwipeSides provides SwipeSides(leading = !appearance.disableLeftSwipes, trailing = !appearance.disableRightSwipes),
                            LocalNavigationGestures provides !appearance.disableNavigationGestures,
                            // Appearance › Fold and unfold animation.
                            LocalFoldAnimation provides appearance.foldAnimation,
                            LocalUriHandler provides links,
                            LocalOrbitDispatchers provides dispatchers,
                            content = { AppLockGate(appLock, content = { navHost(root = root, onRootPop = onRootPop) }) },
                        )
                        // A newer CI build, offered over whatever screen is up (release builds on Android only).
                        UpdatePrompt(updater)
                        // The previous run crashed: offer its report so it can be shared from the phone.
                        CrashReportPrompt(crashes)
                        // Why Orbit asks for a permission, or where to turn it on (any Permissions.request).
                        PermissionPrompts(permissions)
                    }
                }
            }
        }
    }
}

/** Haptic Feedback turned off in Settings. */
private object NoHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}
