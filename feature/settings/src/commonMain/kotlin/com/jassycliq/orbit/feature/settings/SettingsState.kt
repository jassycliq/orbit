package com.jassycliq.orbit.feature.settings

import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen

/** The Settings tab: API keys, the category list and search across every setting. */
data class SettingsState(
    val redditKeyConfigured: Boolean,
    /**
     * The page open in the detail pane beside the list on wide windows (an `inPane` screen), or null for the
     * default one. Phones push pages instead and leave this null.
     */
    val selected: Screen? = null,
    /** The search text; while it isn't blank the list shows the matching settings, live, instead of the categories. */
    val query: String = "",
    val values: SettingsValues = SettingsValues(),
    val eventSink: (SettingsEvent) -> Unit,
) : CircuitUiState
