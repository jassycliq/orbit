package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.core.model.LongSwipeTrigger
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.ThemeMode
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface SettingsCategoryEvent : CircuitUiEvent {
    data object Back : SettingsCategoryEvent
    data class SetTheme(val mode: ThemeMode) : SettingsCategoryEvent
    data class SetPostLayout(val layout: PostLayout) : SettingsCategoryEvent
    data class SetBlurNsfw(val enabled: Boolean) : SettingsCategoryEvent
    data class SetBlurSpoilers(val enabled: Boolean) : SettingsCategoryEvent
    data class SetAutoplayMedia(val mode: AutoplayMode) : SettingsCategoryEvent
    data class SetShowMediaProgress(val enabled: Boolean) : SettingsCategoryEvent
    data class SetDynamicColor(val enabled: Boolean) : SettingsCategoryEvent
    data class SetPureBlack(val enabled: Boolean) : SettingsCategoryEvent
    data class SetLongSwipeTrigger(val trigger: LongSwipeTrigger) : SettingsCategoryEvent
    data class UpdateAppearance(val transform: (AppearanceSettings) -> AppearanceSettings) : SettingsCategoryEvent
    data class UpdateComments(val transform: (CommentSettings) -> CommentSettings) : SettingsCategoryEvent
    data class UpdateFeed(val transform: (FeedSettings) -> FeedSettings) : SettingsCategoryEvent
}
