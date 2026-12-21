package com.jassycliq.orbit.feature.settings

import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen

/** The Settings tab's category list. */
data class SettingsState(
    val redditKeyConfigured: Boolean,
    /**
     * The page open in the detail pane beside the list on wide windows (an [inPane][com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen.inPane]
     * screen), or null for the default one. Phones push pages instead and leave this null.
     */
    val selected: Screen? = null,
    val eventSink: (SettingsEvent) -> Unit,
) : CircuitUiState
