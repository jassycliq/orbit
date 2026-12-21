package com.jassycliq.orbit

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.navigation.ProvideNavigationBackDispatcher
import com.jassycliq.orbit.feature.home.screen.HomeScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.sharedelements.SharedElementTransitionLayout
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
 * The media viewer opens and closes over the current screen instead (see [MediaViewerNavDecoratorFactory]).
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
            circuit.newBuilder().setAnimatedNavDecoratorFactory(MediaViewerNavDecoratorFactory(GestureNavigationDecorationFactory())).build()
        }
        // The saveable nav stack reads LocalCircuitSaver, so it must be remembered inside the locals.
        CircuitCompositionLocals(decorated) {
            val navStack = rememberSaveableNavStack(root = root)
            val navigator = rememberCircuitNavigator(navStack = navStack, onRootPop = { onRootPop() }, enableBackHandler = false)
            ProvideNavigationBackDispatcher {
                // One shared transition layout for the whole app: screen pushes (Navigation scope, from
                // the animated decorator) and list-detail panes (DetailPaneScope) match keys inside it.
                SharedElementTransitionLayout(modifier.fillMaxSize()) {
                    NavigableCircuitContent(navigator = navigator, navStack = navStack, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}
