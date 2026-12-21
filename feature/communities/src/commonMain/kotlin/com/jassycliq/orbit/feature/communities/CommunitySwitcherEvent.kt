package com.jassycliq.orbit.feature.communities

import com.slack.circuit.runtime.CircuitUiEvent

sealed interface CommunitySwitcherEvent : CircuitUiEvent {
    data class QueryChanged(val query: String) : CommunitySwitcherEvent

    /** Opens a feed spec (null = Home). */
    data class Open(val feed: String?) : CommunitySwitcherEvent

    /** The keyboard's Go: opens what was typed. */
    data object Go : CommunitySwitcherEvent
    data object Close : CommunitySwitcherEvent
}
