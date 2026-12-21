package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.slack.circuit.runtime.CircuitUiState

data class SettingsState(
    val appearance: AppearanceSettings,
    val comments: CommentSettings,
    val feed: FeedSettings,
    val redditKeyConfigured: Boolean,
    val eventSink: (SettingsEvent) -> Unit,
) : CircuitUiState
