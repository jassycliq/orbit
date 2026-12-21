package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository

/** An edit to one of the stored settings, from a category page or from search results. */
sealed interface SettingsChange {
    data class Appearance(val transform: (AppearanceSettings) -> AppearanceSettings) : SettingsChange
    data class Comments(val transform: (CommentSettings) -> CommentSettings) : SettingsChange
    data class Feed(val transform: (FeedSettings) -> FeedSettings) : SettingsChange
}

internal suspend fun SettingsRepository.apply(change: SettingsChange) = when (change) {
    is SettingsChange.Appearance -> updateAppearance(change.transform)
    is SettingsChange.Comments -> updateComments(change.transform)
    is SettingsChange.Feed -> updateFeed(change.transform)
}
