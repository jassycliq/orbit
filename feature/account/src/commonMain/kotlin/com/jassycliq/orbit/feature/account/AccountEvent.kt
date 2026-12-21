package com.jassycliq.orbit.feature.account

import com.slack.circuit.runtime.CircuitUiEvent

sealed interface AccountEvent : CircuitUiEvent {
    data object SignIn : AccountEvent
    data class SubmitRedirectUrl(val url: String) : AccountEvent
    data object SignOut : AccountEvent
    data object OpenApiKeys : AccountEvent
    data object DismissError : AccountEvent
}
