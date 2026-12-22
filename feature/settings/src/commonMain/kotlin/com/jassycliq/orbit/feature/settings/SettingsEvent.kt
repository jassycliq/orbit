package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface SettingsEvent : CircuitUiEvent {
    /** Shows it beside the list where the window has room, else as a page. */
    data object OpenApiKeys : SettingsEvent
    data class OpenCategory(val category: SettingsCategory) : SettingsEvent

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
