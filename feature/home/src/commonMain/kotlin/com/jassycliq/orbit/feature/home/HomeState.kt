package com.jassycliq.orbit.feature.home

import com.slack.circuit.runtime.CircuitUiState

data class HomeState(
    val selectedTab: HomeTab,
    /** Unread inbox items, badged on the Inbox tab. */
    val unreadCount: Int,
    val eventSink: (HomeEvent) -> Unit,
) : CircuitUiState
