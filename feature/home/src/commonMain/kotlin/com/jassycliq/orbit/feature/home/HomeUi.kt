package com.jassycliq.orbit.feature.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.components.LocalFoldMotion
import com.jassycliq.orbit.core.designsystem.components.foldContent
import com.jassycliq.orbit.core.designsystem.components.foldShell
import com.jassycliq.orbit.core.designsystem.components.isTwoPaneWindow
import com.jassycliq.orbit.core.designsystem.components.rememberFoldMotion
import com.jassycliq.orbit.core.navigation.rememberOpenDetails
import com.jassycliq.orbit.core.designsystem.components.AccountSwitcherSheet
import com.jassycliq.orbit.core.designsystem.components.BarsVisibility
import com.jassycliq.orbit.core.designsystem.components.LocalBarsVisibility
import com.jassycliq.orbit.core.designsystem.components.LocalWindowAdaptiveInfo
import com.jassycliq.orbit.core.designsystem.components.NestedNavigation
import com.jassycliq.orbit.core.designsystem.components.LocalScrollToTopHost
import com.jassycliq.orbit.core.designsystem.components.OrbitBadgedBox
import com.jassycliq.orbit.core.designsystem.components.ScrollToTopHost
import com.jassycliq.orbit.core.designsystem.components.rememberThrottleFirst
import com.jassycliq.orbit.core.designsystem.components.throttledCombinedClickable
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_switch_feed
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.keyboard.KeyCommandHandler
import com.jassycliq.orbit.core.keyboard.NestedKeyCommands
import com.jassycliq.orbit.core.navigation.FullWindowScreen
import com.jassycliq.orbit.core.navigation.LocalTabRouter
import com.jassycliq.orbit.core.navigation.OrbitBackHandler
import com.jassycliq.orbit.feature.account.screen.AddAccountScreen
import com.jassycliq.orbit.feature.home.resources.Res
import com.jassycliq.orbit.feature.home.resources.switch_account
import com.jassycliq.orbit.feature.home.screen.HomeScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.retained.rememberRetainedStateHolder
import com.slack.circuit.runtime.navigation.isAtRoot
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

/**
 * Tab shell. Material 3 Expressive navigation suite: a short bottom bar on phones, a navigation rail on
 * tablets/unfolded foldables/desktop. Each tab keeps its own back stack (and saveable state) while you switch
 * tabs; back pops the selected tab's stack, back on another tab's first screen goes to Posts, and back on
 * Posts' first screen, the default feed, leaves the app. The subreddit list is a page beside that feed
 * ([TabStack]): swipe right on the feed to show it, left to hide it. Within a tab, full-width swipes go back and forward
 * ([rememberTabNavDecoration]); sliding along the tab bar switches tabs.
 *
 * Folding and unfolding (or resizing) moves the open post, conversation or settings page between a page of its own and
 * the pane beside its list ([TabStack.arrange]), as one motion ([rememberFoldMotion]).
 */
@CircuitInject(HomeScreen::class, AppScope::class)
@Composable
fun HomeUi(state: HomeState, modifier: Modifier = Modifier) {
    val suiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(LocalWindowAdaptiveInfo.current)
    val tabStates = rememberSaveableStateHolder()
    // Retained state per tab too, so a tab's screens (the feed's loaded posts) outlive switching to another tab.
    val tabRetained = rememberRetainedStateHolder()
    val stacks = rememberTabStacks()
    val details = rememberOpenDetails()
    // Switching accounts closes the screens of the one being left, in every tab. Done while composing, before the
    // stacks are read, so none of them runs even once as the new account.
    var stacksAccount by rememberSaveable { mutableStateOf(state.accountKey) }
    if (state.accountKey != null && state.accountKey != stacksAccount) {
        if (stacksAccount != null) {
            stacks.values.forEach { it.leaveAccount() }
            details.leaveAccount()
        }
        stacksAccount = state.accountKey
    }
    val tab = state.selectedTab
    val stack = stacks.getValue(tab)
    val isBottomBar = suiteType == NavigationSuiteType.ShortNavigationBarCompact ||
        suiteType == NavigationSuiteType.ShortNavigationBarMedium ||
        suiteType == NavigationSuiteType.NavigationBar
    // Folding and unfolding, also before the stacks are read: what's open stays open, in the new layout's place for it.
    val fold = rememberFoldMotion(open = !isBottomBar)
    val twoPane = isTwoPaneWindow()
    var stacksTwoPane by rememberSaveable { mutableStateOf(twoPane) }
    if (twoPane != stacksTwoPane) {
        stacksTwoPane = twoPane
        stacks.forEach { (each, tabStack) ->
            if (tabStack.arrange(twoPane, details) && each == tab) {
                if (twoPane) fold.pageWentBeside() else tabStack.currentRecord?.let { fold.pageCameOut(it.key) }
            }
        }
    }
    SideEffect { details.keepOnly(stacks.values.flatMapTo(mutableSetOf()) { each -> each.snapshot()?.map { it.key }.orEmpty() }) }
    val navigator = rememberTabNavigator(
        stack = stack,
        openFullWindow = { state.eventSink(HomeEvent.ChildNavigation(NavEvent.GoTo(it))) },
        onRootPop = { state.eventSink(HomeEvent.TabRootBack) },
    )
    // Screens opened from over the tabs (the media viewer's comments button) land in this tab.
    LocalTabRouter.current?.Attach(navigator)
    OrbitBackHandler(enabled = tab != HomeTab.Posts && stack.isAtRoot) { state.eventSink(HomeEvent.TabRootBack) }
    // One scroll-to-top target per tab: re-tapping the tab at its first screen, or tapping the top bar, scrolls.
    val scrollHosts = remember { HomeTab.entries.associateWith { ScrollToTopHost() } }
    val decoration = rememberTabNavDecoration(stack, fold, details)
    // Hardware keyboard: what the tab's screen doesn't take. Back and forward move through the tab's stack like
    // the swipes (back keeps the screen as forward history), Ctrl+1–5 pick a tab, Ctrl+K opens the Jump Bar.
    KeyCommandHandler { command ->
        when (command) {
            KeyCommand.Back -> navigator.backward()
            KeyCommand.Forward -> navigator.forward()
            KeyCommand.JumpBar -> true.also { state.eventSink(HomeEvent.OpenFeedSwitcher) }
            KeyCommand.ScrollToTop -> scrollHosts.getValue(tab).scrollToTop()
            is KeyCommand.SelectTab -> HomeTab.entries.getOrNull(command.index)?.let { state.eventSink(HomeEvent.SelectTab(it)) } != null
            else -> false
        }
    }
    val tabBarDrag = remember { TabBarDrag() }
    val haptics = LocalHapticFeedback.current
    val topScreen = stack.currentRecord?.screen
    // Hide Bars on Scroll: feeds flip this while scrolling. Only the bottom bar hides; a rail has room.
    val bars = remember { BarsVisibility() }
    val suiteState = rememberNavigationSuiteScaffoldState()
    // A full-window screen (the composer, opened for a result) covers the bar even on a tab's stack.
    val showBar = (bars.visible || !isBottomBar) && topScreen !is FullWindowScreen
    LaunchedEffect(showBar) { if (showBar) suiteState.show() else suiteState.hide() }
    LaunchedEffect(tab, stack.currentRecord?.key) { bars.visible = true }
    NavigationSuiteScaffold(
        navigationSuiteType = suiteType,
        state = suiteState,
        modifier = modifier.fillMaxSize().foldShell(fold),
        navigationItems = {
            HomeTab.entries.forEach { tab ->
                // throttleFirst: a double tap on a tab switches once instead of switching and then popping
                // the tab to its root.
                val select = rememberThrottleFirst {
                    if (tab == state.selectedTab) {
                        // Apollo: pushed screens pop back to the tab's first screen; there, the list scrolls to the top.
                        val tabStack = stacks.getValue(tab)
                        if (tabStack.isAtRoot) scrollHosts.getValue(tab).scrollToTop() else tabStack.popToRoot()
                    }
                    state.eventSink(HomeEvent.SelectTab(tab))
                }
                // Apollo: long-press the Profile tab to switch accounts (the tab shows your username), and the
                // Posts tab for the Jump Bar.
                val longPress = when (tab) {
                    HomeTab.Account -> stringResource(Res.string.switch_account) to HomeEvent.OpenAccountSwitcher
                    HomeTab.Posts -> stringResource(DsRes.string.action_switch_feed) to HomeEvent.OpenFeedSwitcher
                    else -> null
                }
                val gestures = if (longPress != null) {
                    Modifier.throttledCombinedClickable(
                        interactionSource = null,
                        indication = null,
                        onLongClickLabel = longPress.first,
                        onLongClick = { state.eventSink(longPress.second) },
                        onClick = select,
                    )
                } else {
                    Modifier
                }
                val label = (if (tab == HomeTab.Account) state.activeUsername else null) ?: stringResource(tab.label)
                NavigationSuiteItem(
                    selected = tab == state.selectedTab,
                    onClick = select,
                    // Slide along the bar to switch tabs, with a tick for each one.
                    modifier = Modifier.dragAcrossTabs(tab, tabBarDrag, horizontal = isBottomBar) { target ->
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        state.eventSink(HomeEvent.SelectTab(target))
                    },
                    icon = {
                        if (tab == HomeTab.Inbox && state.unreadCount > 0) {
                            OrbitBadgedBox(
                                badge = if (state.unreadCount > 99) "99+" else "${state.unreadCount}",
                                content = { Icon(tab.icon(), contentDescription = null) },
                            )
                        } else {
                            Icon(tab.icon(), contentDescription = null, modifier = gestures)
                        }
                    },
                    label = {
                        // Switching accounts crossfades the Profile tab's username instead of swapping it.
                        OrbitCrossfade(
                            targetState = label,
                            modifier = gestures,
                            contentAlignment = Alignment.Center,
                            fast = true,
                            content = { text -> Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    },
                    navigationSuiteType = suiteType,
                )
            }
        },
    ) {
        if (state.showAccountSwitcher) {
            AccountSwitcherSheet(
                accounts = state.accounts,
                onDismiss = { state.eventSink(HomeEvent.DismissAccountSwitcher) },
                onChange = { state.eventSink(HomeEvent.ChangeAccount(it)) },
                onAdd = {
                    state.eventSink(HomeEvent.DismissAccountSwitcher)
                    navigator.goTo(AddAccountScreen)
                },
            )
        }
        if (state.showFeedSwitcher) {
            FeedSwitcherSheet(
                onOpen = { screen ->
                    stacks.getValue(HomeTab.Posts).push(screen)
                    state.eventSink(HomeEvent.FeedSwitcherClosed(opened = true))
                },
                onDismiss = { state.eventSink(HomeEvent.FeedSwitcherClosed(opened = false)) },
            )
        }
        CompositionLocalProvider(LocalBarsVisibility provides bars, LocalScrollToTopHost provides scrollHosts.getValue(tab), LocalFoldMotion provides fold) {
            tabStates.SaveableStateProvider(tab.name) {
                tabRetained.RetainedStateProvider(tab.name) {
                    key(
                        tab,
                        block = {
                            NestedKeyCommands(
                                content = {
                                    NestedNavigation(
                                        content = {
                                            NavigableCircuitContent(navigator = navigator, navStack = stack, modifier = Modifier.foldContent(fold), decoration = decoration)
                                        },
                                    )
                                },
                            )
                        },
                    )
                }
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
