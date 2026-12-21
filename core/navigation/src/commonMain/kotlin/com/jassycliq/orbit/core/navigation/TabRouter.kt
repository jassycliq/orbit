package com.jassycliq.orbit.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.screen.Screen

/**
 * Hands screens the app's root navigator gets while the tab shell is on top over to the selected tab's own
 * back stack, so a screen opened from over the tabs (the media viewer's comments button) lands in the tab
 * underneath instead of covering the tab bar. While the shell isn't composed (the viewer covers it), screens
 * wait and open in the tab once it's back.
 */
class TabRouter {
    private var target: Navigator? = null
    private val pending = mutableListOf<Screen>()

    fun goTo(screen: Screen): Boolean {
        val navigator = target ?: return pending.add(screen)
        return navigator.goTo(screen)
    }

    /** Makes [navigator] (the selected tab's) the one that receives screens while composed. */
    @Composable
    fun Attach(navigator: Navigator) {
        DisposableEffect(navigator) {
            target = navigator
            pending.forEach(navigator::goTo)
            pending.clear()
            onDispose { if (target === navigator) target = null }
        }
    }
}

/** The tab shell's router, provided by the nav host; null where there's no tab shell. */
val LocalTabRouter = staticCompositionLocalOf<TabRouter?> { null }
