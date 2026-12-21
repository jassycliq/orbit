package com.jassycliq.orbit.feature.search

import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.UserProfile
import com.slack.circuit.runtime.CircuitUiState

data class SearchState(
    val query: String,
    /** Communities matching [query], as you type. */
    val results: List<Subreddit>,
    val subscriptions: List<Subreddit>,
    val isLoading: Boolean,
    val error: String?,
    /** Users matching [query], where the source can search users. */
    val users: List<UserProfile> = emptyList(),
    /** Busy communities, shown before you type. */
    val trending: List<Subreddit> = emptyList(),
    /** Your recent post searches on this source, newest first. */
    val recent: List<String> = emptyList(),
    val canSearchPosts: Boolean = true,
    val canSearchUsers: Boolean = true,
    val eventSink: (SearchEvent) -> Unit,
) : CircuitUiState
