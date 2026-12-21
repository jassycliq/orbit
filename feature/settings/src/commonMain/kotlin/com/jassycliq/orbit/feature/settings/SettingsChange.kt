package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository

/** An edit to one of the stored settings, from a category page or from search results. */
sealed interface SettingsChange {
    data class Appearance(val transform: (AppearanceSettings) -> AppearanceSettings) : SettingsChange
    data class Comments(val transform: (CommentSettings) -> CommentSettings) : SettingsChange
    data class Feed(val transform: (FeedSettings) -> FeedSettings) : SettingsChange
    data class SetDefaultFeed(val feed: DefaultFeed) : SettingsChange
}

internal suspend fun applySettingsChange(change: SettingsChange, settings: SettingsRepository, communityPrefs: CommunityPrefsRepository) =
    when (change) {
        is SettingsChange.Appearance -> settings.updateAppearance(change.transform)
        is SettingsChange.Comments -> settings.updateComments(change.transform)
        is SettingsChange.Feed -> settings.updateFeed(change.transform)
        is SettingsChange.SetDefaultFeed -> communityPrefs.setDefaultFeed(change.feed)
    }
