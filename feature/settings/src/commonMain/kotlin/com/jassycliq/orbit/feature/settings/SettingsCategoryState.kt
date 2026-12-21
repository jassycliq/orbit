package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.slack.circuit.runtime.CircuitUiState

/** One category page. Every page reads the same settings; [category] picks the rows it shows. */
data class SettingsCategoryState(
    val category: SettingsCategory,
    /** Shown in the pane beside the category list, so there's no back button. */
    val inPane: Boolean,
    val values: SettingsValues,
    val eventSink: (SettingsCategoryEvent) -> Unit,
) : CircuitUiState
