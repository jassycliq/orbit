package com.jassycliq.orbit.feature.communities

import com.jassycliq.orbit.core.model.Subreddit
import com.slack.circuit.runtime.CircuitUiState

data class CommunitySwitcherState(
    val query: String,
    /** Favorites (blank query) or the favorites and subscriptions that match what you typed. */
    val quick: List<Subreddit>,
    val favoriteNames: Set<String>,
    /** The source's community search for [query], minus what [quick] already lists. */
    val results: List<Subreddit>,
    val isSearching: Boolean,
    val eventSink: (CommunitySwitcherEvent) -> Unit,
) : CircuitUiState
