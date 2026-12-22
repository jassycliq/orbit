package com.jassycliq.orbit.feature.account

import com.jassycliq.orbit.core.model.AccountChange
import com.jassycliq.orbit.core.model.ProfileSection
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface AccountEvent : CircuitUiEvent {
    /** Signs in to the service in use. */
    data object SignIn : AccountEvent
    data class SubmitRedirectUrl(val url: String) : AccountEvent

    /** Password sources: sign in with these (the 2FA code is blank when the account has none). */
    data class SubmitPassword(val username: String, val password: String, val twoFactorCode: String) : AccountEvent
    data object SignOut : AccountEvent
    data object OpenApiKeys : AccountEvent
    data object DismissError : AccountEvent

    data class OpenSection(val section: ProfileSection) : AccountEvent
    data object OpenSwitcher : AccountEvent
    data object DismissSwitcher : AccountEvent
    data class ChangeAccount(val change: AccountChange) : AccountEvent
    data object AddAccount : AccountEvent
}
