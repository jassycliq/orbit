package com.jassycliq.orbit.feature.search

import com.slack.circuit.runtime.CircuitUiEvent

sealed interface SearchEvent : CircuitUiEvent {
    data class QueryChanged(val query: String) : SearchEvent
    /** null = front page; "popular"/"all" or a subreddit name otherwise. */
    data class Open(val subreddit: String?) : SearchEvent
}
