package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface SettingsEvent : CircuitUiEvent {
    /** [inline]: show it in the detail pane beside the list rather than pushing a page. */
    data class OpenApiKeys(val inline: Boolean) : SettingsEvent
    data class OpenCategory(val category: SettingsCategory, val inline: Boolean) : SettingsEvent

    /** Navigation from the page in the detail pane: a pop closes it, anything else goes to the tab's stack. */
    data class PaneNavigation(val event: NavEvent) : SettingsEvent
    data class Search(val query: String) : SettingsEvent

    /** A setting changed from the search results. */
    data class Change(val change: SettingsChange) : SettingsEvent

    /** Check for updates, tapped in the search results. */
    data object CheckForUpdates : SettingsEvent

    /** Blocked users, tapped in the search results. */
    data object OpenBlockedUsers : SettingsEvent
}
