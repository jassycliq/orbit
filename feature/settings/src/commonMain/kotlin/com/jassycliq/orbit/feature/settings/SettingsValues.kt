package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.jassycliq.orbit.core.designsystem.theme.isDynamicColorAvailable
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository

/** Everything the settings rows show. [dynamicColorAvailable]: the platform has wallpaper (Material You) colors. */
data class SettingsValues(
    val appearance: AppearanceSettings = AppearanceSettings(),
    val comments: CommentSettings = CommentSettings(),
    val feed: FeedSettings = FeedSettings(),
    val dynamicColorAvailable: Boolean = false,
    /** "Default Reddit to Load", for the active source. */
    val defaultFeed: DefaultFeed = DefaultFeed(),
    /** Your favorites, offered as default feeds. */
    val favorites: List<String> = emptyList(),
    /** The Check for updates row, or null on builds that can't update themselves. */
    val updates: UpdateCheckStatus? = null,
)

/** The stored settings, as presenters read them. */
@Composable
internal fun collectSettingsValues(
    settings: SettingsRepository,
    communityPrefs: CommunityPrefsRepository,
    updates: UpdateCheckStatus?,
): SettingsValues {
    val appearance by settings.appearance.collectAsState(AppearanceSettings())
    val comments by settings.comments.collectAsState(CommentSettings())
    val feed by settings.feed.collectAsState(FeedSettings())
    val defaultFeed by communityPrefs.defaultFeed.collectAsState(DefaultFeed())
    val favorites by communityPrefs.favorites.collectAsState(emptyList())
    return SettingsValues(appearance, comments, feed, isDynamicColorAvailable, defaultFeed, favorites, updates)
}
