package com.jassycliq.orbit.feature.link

import com.slack.circuit.runtime.CircuitUiEvent

sealed interface LinkEvent : CircuitUiEvent {
    data object Retry : LinkEvent
    data object OpenInBrowser : LinkEvent
    data object ExternalOpened : LinkEvent
    data object Back : LinkEvent
}
