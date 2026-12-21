package com.jassycliq.orbit.feature.settings

import com.slack.circuit.runtime.CircuitUiEvent

sealed interface BlockedUsersEvent : CircuitUiEvent {
    data object Back : BlockedUsersEvent
    data object Refresh : BlockedUsersEvent
    data class OpenUser(val name: String) : BlockedUsersEvent
    data class Unblock(val name: String) : BlockedUsersEvent
    data object MessageShown : BlockedUsersEvent
}
