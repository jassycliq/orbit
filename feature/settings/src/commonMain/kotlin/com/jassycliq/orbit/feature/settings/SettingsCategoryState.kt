package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.slack.circuit.runtime.CircuitUiState

/** One category page's settings. Every page reads the same stores; [category] picks the rows it shows. */
data class SettingsCategoryState(
    val category: SettingsCategory,
    /** Shown in the pane beside the category list, so there's no back button. */
    val inPane: Boolean,
    val appearance: AppearanceSettings,
    val comments: CommentSettings,
    val feed: FeedSettings,
    /** Whether the platform has wallpaper (Material You) colors, so the switch is worth showing. */
    val dynamicColorAvailable: Boolean = false,
    val eventSink: (SettingsCategoryEvent) -> Unit,
) : CircuitUiState
