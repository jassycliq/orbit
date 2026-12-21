package com.jassycliq.orbit.feature.communities

import com.jassycliq.orbit.core.model.AccountList
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.slack.circuit.runtime.CircuitUiState

data class CommunitiesState(
    /** True on Reddit (titles say "Subreddits"); other sources say "Communities". */
    val isReddit: Boolean,
    val query: String,
    /** Every signed-in account on every service, and the one in use. */
    val accounts: AccountList = AccountList(),
    /** Favorites in your order, filled in from subscriptions where they match. */
    val favorites: List<Subreddit>,
    val favoriteNames: Set<String>,
    val multireddits: List<Multireddit>,
    /** Apollo's Moderator section: the communities you moderate, A-Z, filtered by [query]. */
    val moderated: List<Subreddit> = emptyList(),
    /** Subscriptions A-Z under their index letters, filtered by [query]. */
    val sections: List<Pair<Char, List<Subreddit>>>,
    val isLoading: Boolean,
    val error: String?,
    val signedIn: Boolean,
    /** Edit mode: reorder and remove favorites, unsubscribe, delete multireddits. */
    val editing: Boolean,
    val defaultFeed: DefaultFeed,
    val capabilities: SourceCapabilities,
    val message: String?,
    val eventSink: (CommunitiesEvent) -> Unit,
) : CircuitUiState {
    fun isFavorite(name: String): Boolean = name.lowercase() in favoriteNames
}
