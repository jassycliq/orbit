package com.jassycliq.orbit.feature.home

import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface HomeEvent : CircuitUiEvent {
    data class SelectTab(val tab: HomeTab) : HomeEvent

    /** Navigation from the active tab's content, forwarded to the app navigator. */
    data class ChildNavigation(val event: NavEvent) : HomeEvent

    /** Long-press on the Profile tab: Apollo's quick account switcher. */
    data object OpenAccountSwitcher : HomeEvent
    data object DismissAccountSwitcher : HomeEvent
    data class SwitchAccount(val username: String) : HomeEvent

    /** "Add account" from the switcher: signing in happens on the Profile tab. */
    data object AddAccount : HomeEvent
    data class MoveAccount(val from: Int, val to: Int) : HomeEvent
    data class RemoveAccount(val username: String) : HomeEvent
}
