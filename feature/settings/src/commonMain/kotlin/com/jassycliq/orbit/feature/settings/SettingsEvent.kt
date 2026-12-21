package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.core.model.LongSwipeTrigger
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.ThemeMode
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface SettingsEvent : CircuitUiEvent {
    data object OpenApiKeys : SettingsEvent
    data class SetTheme(val mode: ThemeMode) : SettingsEvent
    data class SetPostLayout(val layout: PostLayout) : SettingsEvent
    data class SetBlurNsfw(val enabled: Boolean) : SettingsEvent
    data class SetBlurSpoilers(val enabled: Boolean) : SettingsEvent
    data class SetAutoplayMedia(val mode: AutoplayMode) : SettingsEvent
    data class SetShowMediaProgress(val enabled: Boolean) : SettingsEvent
    data class SetDynamicColor(val enabled: Boolean) : SettingsEvent
    data class SetPureBlack(val enabled: Boolean) : SettingsEvent
    data class SetLongSwipeTrigger(val trigger: LongSwipeTrigger) : SettingsEvent
    data class UpdateAppearance(val transform: (AppearanceSettings) -> AppearanceSettings) : SettingsEvent
    data class UpdateComments(val transform: (CommentSettings) -> CommentSettings) : SettingsEvent
    data class SetDefaultFeed(val feed: DefaultFeed) : SettingsEvent
    data class UpdateFeed(val transform: (FeedSettings) -> FeedSettings) : SettingsEvent
}
