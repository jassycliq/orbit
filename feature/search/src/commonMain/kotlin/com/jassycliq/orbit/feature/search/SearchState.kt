package com.jassycliq.orbit.feature.search

import com.jassycliq.orbit.core.model.Subreddit
import com.slack.circuit.runtime.CircuitUiState

data class SearchState(
    val query: String,
    val results: List<Subreddit>,
    val subscriptions: List<Subreddit>,
    val isLoading: Boolean,
    val error: String?,
    val eventSink: (SearchEvent) -> Unit,
) : CircuitUiState
