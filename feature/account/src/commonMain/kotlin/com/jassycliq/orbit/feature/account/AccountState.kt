package com.jassycliq.orbit.feature.account

import com.jassycliq.orbit.core.model.AccountList
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.SignInMethod
import com.jassycliq.orbit.core.model.SourceKind
import com.slack.circuit.runtime.CircuitUiState

data class AccountState(
    val auth: AuthState,
    /** Every signed-in account on every service, for the switcher. */
    val allAccounts: AccountList,
    val isWorking: Boolean,
    /** True after the consent page opened in an external browser: the user pastes the final URL back. */
    val awaitingPastedUrl: Boolean,
    val showSwitcher: Boolean,
    val error: String?,
    /** Your profile's lists that the data source has. */
    val sections: List<ProfileSection> = ProfileSection.visibleFor(isSelf = true),
    /** The source being signed in to, for naming it. */
    val source: SourceKind = SourceKind.Reddit,
    /** How that source signs in: a consent page (Reddit) or username and password (Lemmy). */
    val signInMethod: SignInMethod = SignInMethod.OAuth,
    /** Password sources: show the sign-in form (while signed out). */
    val showPasswordForm: Boolean = false,
    val eventSink: (AccountEvent) -> Unit,
) : CircuitUiState
