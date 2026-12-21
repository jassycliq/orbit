package com.jassycliq.orbit.feature.home

import com.jassycliq.orbit.core.model.Accounts
import com.slack.circuit.runtime.CircuitUiState

data class HomeState(
    val selectedTab: HomeTab,
    /** The active account's name, shown as the Profile tab's label (null when signed out). */
    val activeUsername: String?,
    val accounts: Accounts,
    val showAccountSwitcher: Boolean,
    val eventSink: (HomeEvent) -> Unit,
) : CircuitUiState
