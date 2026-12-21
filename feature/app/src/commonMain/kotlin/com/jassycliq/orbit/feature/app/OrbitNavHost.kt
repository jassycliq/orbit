package com.jassycliq.orbit.feature.app

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.keyboard.KeyCommandDispatcher
import com.jassycliq.orbit.core.keyboard.KeyCommandHandler
import com.jassycliq.orbit.core.keyboard.KeyboardShortcutsHost
import com.jassycliq.orbit.core.keyboard.NestedKeyCommands
import com.jassycliq.orbit.core.keyboard.rememberKeyboardBack
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import com.jassycliq.orbit.core.designsystem.components.OrbitSharedElementLayout
import com.jassycliq.orbit.core.designsystem.components.LocalSharedElementSources
import com.jassycliq.orbit.core.designsystem.components.SharedElementSources
import com.jassycliq.orbit.core.navigation.FullWindowScreen
import com.jassycliq.orbit.core.navigation.LocalTabRouter
import com.jassycliq.orbit.core.navigation.ProvideNavigationBackDispatcher
import com.jassycliq.orbit.core.navigation.TabRouter
import com.jassycliq.orbit.feature.home.screen.HomeScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.navigation.NavStack
import com.slack.circuit.runtime.navigation.isAtRoot
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuitx.gesturenavigation.GestureNavigationDecorationFactory
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Circuit navigation over a saveable stack rooted at [root]: the tab shell normally, or the linked screen
 * when the app was opened from a link. The CircuitX gesture decorator owns back (predictive back on
 * Android 14+), so the navigator's own back handler is off to avoid double pops. [onRootPop] runs when a
 * screen asks to pop the root (a deep link's toolbar back arrow), so the host can close.
 * Overlay screens (the media viewer) open over the current screen instead, which stays composed underneath
 * (see [OverlayNavDecoration]).
 *
 * The tab shell keeps a back stack per tab; this stack only holds what covers the tabs (the shell itself,
 * [FullWindowScreen]s, or a deep link's screens). Anything else opened here while the shell is on top goes
 * to the selected tab through [TabRouter].
 * Shared elements (designsystem `SharedElements.kt`) fly between screens on top of these transitions.
 */
@Inject
@SingleIn(AppScope::class)
@OptIn(ExperimentalSharedTransitionApi::class)
class OrbitNavHost(private val circuit: Circuit) {
    @Composable
    operator fun invoke(
        modifier: Modifier = Modifier,
        root: Screen = HomeScreen,
        onRootPop: () -> Unit = {},
    ) {
        val decorated = remember(circuit) {
            circuit.newBuilder().setAnimatedNavDecoratorFactory(OverlayScreenNavDecoratorFactory(GestureNavigationDecorationFactory())).build()
        }
        val decoration = remember(decorated) { OverlayNavDecoration(decorated.defaultNavDecoration) }
        // The saveable nav stack reads LocalCircuitSaver, so it must be remembered inside the locals.
        CircuitCompositionLocals(decorated) {
            val navStack = rememberSaveableNavStack(root = root)
            val circuitNavigator = rememberCircuitNavigator(navStack = navStack, onRootPop = { onRootPop() }, enableBackHandler = false)
            val tabRouter = remember { TabRouter() }
            val sharedSources = remember { SharedElementSources() }
            val keyCommands = remember { KeyCommandDispatcher() }
            var showShortcuts by remember { mutableStateOf(false) }
            val navigator = remember(circuitNavigator, tabRouter) { TabAwareNavigator(circuitNavigator, navStack, tabRouter) }
            ProvideNavigationBackDispatcher {
                CompositionLocalProvider(LocalTabRouter provides tabRouter, LocalSharedElementSources provides sharedSources) {
                    // One shared transition layout for the whole app: screen pushes (Navigation scope, from
                    // the animated decorator) and list-detail panes (DetailPaneScope) match keys inside it.
                    // Hardware keyboard: screens take the shortcuts they handle, deepest first; what none of them
                    // takes ends here (back through the system back dispatcher, the shortcuts sheet).
                    KeyboardShortcutsHost(keyCommands, modifier.fillMaxSize()) {
                        val keyboardBack = rememberKeyboardBack()
                        KeyCommandHandler { command ->
                            when (command) {
                                // Nothing takes back (desktop's app stack has no back handler): pop it directly.
                                KeyCommand.Back -> keyboardBack() || (!navStack.isAtRoot && navigator.pop() != null)
                                KeyCommand.ShowShortcuts -> true.also { showShortcuts = true }
                                else -> false
                            }
                        }
                        NestedKeyCommands {
                            OrbitSharedElementLayout(
                                Modifier.fillMaxSize(),
                                content = { NavigableCircuitContent(navigator = navigator, navStack = navStack, modifier = Modifier.fillMaxSize(), decoration = decoration) },
                            )
                        }
                    }
                    if (showShortcuts) ShortcutsSheet(onDismiss = { showShortcuts = false })
                }
            }
        }
    }
}

/** Sends ordinary screens opened over the tab shell into the selected tab (see [TabRouter]). */
private class TabAwareNavigator(
    private val delegate: Navigator,
    private val navStack: NavStack<*>,
    private val tabRouter: TabRouter,
) : Navigator by delegate {
    override fun goTo(screen: Screen): Boolean =
        if (screen !is FullWindowScreen && navStack.currentRecord?.screen is HomeScreen) {
            tabRouter.goTo(screen)
        } else {
            delegate.goTo(screen)
        }
}
