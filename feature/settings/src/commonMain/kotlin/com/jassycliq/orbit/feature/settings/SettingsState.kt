package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.slack.circuit.runtime.CircuitUiState

data class SettingsState(
    val appearance: AppearanceSettings,
    val redditKeyConfigured: Boolean,
    val eventSink: (SettingsEvent) -> Unit,
) : CircuitUiState
