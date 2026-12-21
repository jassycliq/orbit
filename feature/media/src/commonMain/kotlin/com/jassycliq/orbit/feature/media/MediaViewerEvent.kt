package com.jassycliq.orbit.feature.media

import com.slack.circuit.runtime.CircuitUiEvent

sealed interface MediaViewerEvent : CircuitUiEvent {
    data object Dismiss : MediaViewerEvent
    data object OpenComments : MediaViewerEvent
}
