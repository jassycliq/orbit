package com.jassycliq.orbit.feature.account

import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.ProfileSection
import com.slack.circuit.runtime.CircuitUiState

data class AccountState(
    val auth: AuthState,
    val accounts: Accounts,
    val isWorking: Boolean,
    /** True after the consent page opened in an external browser: the user pastes the final URL back. */
    val awaitingPastedUrl: Boolean,
    val showSwitcher: Boolean,
    val error: String?,
    /** Your profile's lists that the data source has. */
    val sections: List<ProfileSection> = ProfileSection.visibleFor(isSelf = true),
    val eventSink: (AccountEvent) -> Unit,
) : CircuitUiState
