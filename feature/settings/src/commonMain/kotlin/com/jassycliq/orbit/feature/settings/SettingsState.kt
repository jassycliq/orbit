package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.slack.circuit.runtime.CircuitUiState

data class SettingsState(
    val appearance: AppearanceSettings,
    val comments: CommentSettings,
    val feed: FeedSettings,
    val redditKeyConfigured: Boolean,
    /** Whether the platform has wallpaper (Material You) colors, so the switch is worth showing. */
    val dynamicColorAvailable: Boolean = false,
    /** "Default Reddit to Load", for the active source. */
    val defaultFeed: DefaultFeed = DefaultFeed(),
    /** Your favorites, offered as default feeds. */
    val favorites: List<String> = emptyList(),
    val eventSink: (SettingsEvent) -> Unit,
) : CircuitUiState
