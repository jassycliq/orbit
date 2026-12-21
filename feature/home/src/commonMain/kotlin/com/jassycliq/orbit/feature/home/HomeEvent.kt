package com.jassycliq.orbit.feature.home

import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface HomeEvent : CircuitUiEvent {
    data class SelectTab(val tab: HomeTab) : HomeEvent

    /** Navigation from the active tab that leaves its stack (a full-window screen), forwarded to the app navigator. */
    data class ChildNavigation(val event: NavEvent) : HomeEvent

    /** Back (or a pop) on a tab's root screen: other tabs fall back to Posts, Posts leaves the app. */
    data object TabRootBack : HomeEvent

    /** Long-press on the Posts tab: Apollo's Jump Bar (feed switcher). */
    data object OpenFeedSwitcher : HomeEvent

    /** The Jump Bar closed; [opened] is the feed it picked (pushed onto the Posts tab), if any. */
    data class FeedSwitcherClosed(val opened: Boolean) : HomeEvent

    /** Long-press on the Profile tab: Apollo's quick account switcher. */
    data object OpenAccountSwitcher : HomeEvent
    data object DismissAccountSwitcher : HomeEvent
    data class SwitchAccount(val username: String) : HomeEvent

    /** "Add account" from the switcher: signing in happens on the Profile tab. */
    data object AddAccount : HomeEvent
    data class MoveAccount(val from: Int, val to: Int) : HomeEvent
    data class RemoveAccount(val username: String) : HomeEvent
}
