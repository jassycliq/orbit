package com.jassycliq.orbit.feature.account

import com.jassycliq.orbit.core.model.ProfileSection
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface AccountEvent : CircuitUiEvent {
    /** Signs in, or adds another account when one is already signed in. */
    data object SignIn : AccountEvent
    data class SubmitRedirectUrl(val url: String) : AccountEvent

    /** Password sources: sign in with these (the 2FA code is blank when the account has none). */
    data class SubmitPassword(val username: String, val password: String, val twoFactorCode: String) : AccountEvent
    data object CancelPasswordForm : AccountEvent
    data object SignOut : AccountEvent
    data object OpenApiKeys : AccountEvent
    data object DismissError : AccountEvent

    data class OpenSection(val section: ProfileSection) : AccountEvent
    data object OpenSwitcher : AccountEvent
    data object DismissSwitcher : AccountEvent
    data class SwitchAccount(val username: String) : AccountEvent
    data class MoveAccount(val from: Int, val to: Int) : AccountEvent
    data class RemoveAccount(val username: String) : AccountEvent
}
