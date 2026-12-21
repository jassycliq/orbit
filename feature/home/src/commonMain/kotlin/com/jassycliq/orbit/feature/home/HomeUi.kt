package com.jassycliq.orbit.feature.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.components.AccountSwitcherSheet
import com.jassycliq.orbit.core.designsystem.components.BarsVisibility
import com.jassycliq.orbit.core.designsystem.components.LocalBarsVisibility
import com.jassycliq.orbit.core.designsystem.components.LocalWindowAdaptiveInfo
import com.jassycliq.orbit.core.designsystem.components.rememberThrottleFirst
import com.jassycliq.orbit.core.designsystem.components.throttledCombinedClickable
import com.jassycliq.orbit.feature.home.resources.Res
import com.jassycliq.orbit.feature.home.resources.switch_account
import com.jassycliq.orbit.feature.home.screen.HomeScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.CircuitContent
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

/**
 * Tab shell. Material 3 Expressive navigation suite: a short bottom bar on phones, a navigation rail on
 * tablets/unfolded foldables/desktop. Each tab's saveable state survives switching tabs.
 */
@CircuitInject(HomeScreen::class, AppScope::class)
@Composable
fun HomeUi(state: HomeState, modifier: Modifier = Modifier) {
    val suiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(LocalWindowAdaptiveInfo.current)
    val tabStates = rememberSaveableStateHolder()
    // Hide Bars on Scroll: feeds flip this while scrolling. Only the bottom bar hides; a rail has room.
    val bars = remember { BarsVisibility() }
    val suiteState = rememberNavigationSuiteScaffoldState()
    val isBottomBar = suiteType == NavigationSuiteType.ShortNavigationBarCompact ||
        suiteType == NavigationSuiteType.ShortNavigationBarMedium ||
        suiteType == NavigationSuiteType.NavigationBar
    val showBar = bars.visible || !isBottomBar
    LaunchedEffect(showBar) { if (showBar) suiteState.show() else suiteState.hide() }
    LaunchedEffect(state.selectedTab) { bars.visible = true }
    NavigationSuiteScaffold(
        navigationSuiteType = suiteType,
        state = suiteState,
        modifier = modifier.fillMaxSize(),
        navigationItems = {
            HomeTab.entries.forEach { tab ->
                // throttleFirst: a double tap on a tab switches once instead of switching and then popping
                // the tab to its root.
                val select = rememberThrottleFirst { state.eventSink(HomeEvent.SelectTab(tab)) }
                // Apollo: long-press the Profile tab to switch accounts. The tab shows your username.
                val gestures = if (tab == HomeTab.Account) {
                    Modifier.throttledCombinedClickable(
                        interactionSource = null,
                        indication = null,
                        onLongClickLabel = stringResource(Res.string.switch_account),
                        onLongClick = { state.eventSink(HomeEvent.OpenAccountSwitcher) },
                        onClick = select,
                    )
                } else {
                    Modifier
                }
                val label = (if (tab == HomeTab.Account) state.activeUsername else null) ?: stringResource(tab.label)
                NavigationSuiteItem(
                    selected = tab == state.selectedTab,
                    onClick = select,
                    icon = {
                        if (tab == HomeTab.Inbox && state.unreadCount > 0) {
                            BadgedBox(badge = { Badge { Text(if (state.unreadCount > 99) "99+" else "${state.unreadCount}") } }) {
                                Icon(tab.icon(), contentDescription = null)
                            }
                        } else {
                            Icon(tab.icon(), contentDescription = null, modifier = gestures)
                        }
                    },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = gestures) },
                    navigationSuiteType = suiteType,
                )
            }
        },
    ) {
        if (state.showAccountSwitcher) {
            AccountSwitcherSheet(
                accounts = state.accounts,
                onDismiss = { state.eventSink(HomeEvent.DismissAccountSwitcher) },
                onSwitch = { state.eventSink(HomeEvent.SwitchAccount(it)) },
                onAdd = { state.eventSink(HomeEvent.AddAccount) },
                onMove = { from, to -> state.eventSink(HomeEvent.MoveAccount(from, to)) },
                onRemove = { state.eventSink(HomeEvent.RemoveAccount(it)) },
            )
        }
        val tab = state.selectedTab
        CompositionLocalProvider(LocalBarsVisibility provides bars) {
            tabStates.SaveableStateProvider(tab.name) {
                CircuitContent(
                    screen = tab.screen,
                    onNavEvent = { state.eventSink(HomeEvent.ChildNavigation(it)) },
                )
            }
        }
    }
}

private fun HomeTab.icon(): ImageVector = when (this) {
    HomeTab.Posts -> Icons.Filled.Home
    HomeTab.Inbox -> Icons.Filled.Email
    HomeTab.Search -> Icons.Filled.Search
    HomeTab.Account -> Icons.Filled.AccountCircle
    HomeTab.Settings -> Icons.Filled.Settings
}
