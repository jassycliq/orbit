package com.jassycliq.orbit.feature.home

import com.jassycliq.orbit.core.model.AccountList
import com.slack.circuit.runtime.CircuitUiState

data class HomeState(
    val selectedTab: HomeTab,
    /** Identifies the account in use (or browsing a server signed out); null until it's known. */
    val accountKey: String?,
    /** The active account's name, shown as the Profile tab's label (null when signed out). */
    val activeUsername: String?,
    /** Every signed-in account on every service, for the switcher. */
    val accounts: AccountList,
    val showAccountSwitcher: Boolean,
    /** The Jump Bar, opened by a long-press on the Posts tab. */
    val showFeedSwitcher: Boolean,
    /** Unread inbox items, badged on the Inbox tab. */
    val unreadCount: Int,
    val eventSink: (HomeEvent) -> Unit,
) : CircuitUiState
