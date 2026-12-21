package com.jassycliq.orbit.feature.search

import com.slack.circuit.runtime.CircuitUiEvent

sealed interface SearchEvent : CircuitUiEvent {
    data class QueryChanged(val query: String) : SearchEvent

    /** null = front page; "popular"/"all" or a subreddit name otherwise. */
    data class Open(val subreddit: String?) : SearchEvent

    /** Opens post results for [query] (and remembers it under Recent searches). */
    data class SearchPosts(val query: String) : SearchEvent
    data class OpenUser(val username: String) : SearchEvent
    data class RemoveRecent(val query: String) : SearchEvent
    data object ClearRecent : SearchEvent
}
