package com.jassycliq.orbit.feature.account

import com.jassycliq.orbit.core.model.SourceKind
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface AddAccountEvent : CircuitUiEvent {
    data class PickSource(val source: SourceKind) : AddAccountEvent
    data class InstanceChanged(val instance: String) : AddAccountEvent
    data class SubmitPassword(val username: String, val password: String, val twoFactorCode: String) : AddAccountEvent

    /** Opens the service's own sign-in page (Reddit). */
    data object SignInOnWebsite : AddAccountEvent
    data class SubmitRedirectUrl(val url: String) : AddAccountEvent
    data object BrowseSignedOut : AddAccountEvent
    data object OpenApiKeys : AddAccountEvent
    data object DismissError : AddAccountEvent
    data object Back : AddAccountEvent
}
