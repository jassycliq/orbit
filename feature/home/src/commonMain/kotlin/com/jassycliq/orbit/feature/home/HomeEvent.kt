package com.jassycliq.orbit.feature.home

import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface HomeEvent : CircuitUiEvent {
    data class SelectTab(val tab: HomeTab) : HomeEvent

    /** Navigation from the active tab's content, forwarded to the app navigator. */
    data class ChildNavigation(val event: NavEvent) : HomeEvent
}
