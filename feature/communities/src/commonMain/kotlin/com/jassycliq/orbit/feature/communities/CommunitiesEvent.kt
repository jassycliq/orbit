package com.jassycliq.orbit.feature.communities

import com.jassycliq.orbit.core.model.AccountChange
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface CommunitiesEvent : CircuitUiEvent {
    data class QueryChanged(val query: String) : CommunitiesEvent

    /** Opens a feed: [feed] is the data API's feed spec (null = Home); [title] names a multireddit. */
    data class Open(val feed: String?, val title: String? = null) : CommunitiesEvent

    /** The search field's Go: opens what was typed as a community name. */
    data object GoToQuery : CommunitiesEvent
    data class OpenAbout(val name: String) : CommunitiesEvent
    data class SetFavorite(val name: String, val favorite: Boolean) : CommunitiesEvent
    data class MoveFavorite(val from: Int, val to: Int) : CommunitiesEvent
    data class Unsubscribe(val community: Subreddit) : CommunitiesEvent
    data class DeleteMultireddit(val multireddit: Multireddit) : CommunitiesEvent
    data class SetDefault(val feed: DefaultFeed, val label: String) : CommunitiesEvent
    data class ChangeAccount(val change: AccountChange) : CommunitiesEvent
    data object AddAccount : CommunitiesEvent
    data object ToggleEditing : CommunitiesEvent
    data object Refresh : CommunitiesEvent
    data object MessageShown : CommunitiesEvent
}
