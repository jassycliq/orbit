package com.jassycliq.orbit.feature.home

import com.slack.circuit.runtime.CircuitUiState

data class HomeState(
    val selectedTab: HomeTab,
    val eventSink: (HomeEvent) -> Unit,
) : CircuitUiState
