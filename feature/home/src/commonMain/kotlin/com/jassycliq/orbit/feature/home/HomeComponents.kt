package com.jassycliq.orbit.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.jassycliq.orbit.core.navigation.FullWindowScreen
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.navigation.NavStack
import com.slack.circuit.runtime.screen.Screen

/** One saveable back stack per tab, each rooted at its tab's screen, kept while you switch tabs. */
@Composable
internal fun rememberTabStacks(): Map<HomeTab, NavStack<out NavStack.Record>> =
    HomeTab.entries.associateWith { tab -> key(tab) { rememberSaveableNavStack(root = tab.screen) } }

/**
 * The navigator for one tab's [stack]. Screens push onto the tab; [FullWindowScreen]s go to [openFullWindow]
 * (the app's stack, over the tab bar); popping the tab's root calls [onRootPop].
 */
@Composable
internal fun rememberTabNavigator(
    stack: NavStack<out NavStack.Record>,
    openFullWindow: (Screen) -> Unit,
    onRootPop: () -> Unit,
): Navigator {
    val currentOpenFullWindow by rememberUpdatedState(openFullWindow)
    val tabNavigator = rememberCircuitNavigator(navStack = stack, onRootPop = { onRootPop() }, enableBackHandler = false)
    return remember(tabNavigator) {
        object : Navigator by tabNavigator {
            override fun goTo(screen: Screen): Boolean {
                if (screen !is FullWindowScreen) return tabNavigator.goTo(screen)
                currentOpenFullWindow(screen)
                return true
            }
        }
    }
}

/** Apollo: tapping the tab you're on goes back to that tab's first screen. Returns whether anything popped. */
internal fun NavStack<out NavStack.Record>.popToRoot(): Boolean {
    if (size <= 1) return false
    while (size > 1) pop()
    return true
}
