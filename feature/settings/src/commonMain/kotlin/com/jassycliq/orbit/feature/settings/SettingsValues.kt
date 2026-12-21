package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.jassycliq.orbit.core.designsystem.theme.isDynamicColorAvailable
import androidx.compose.runtime.remember
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.applock.AppLockSettings
import com.jassycliq.orbit.data.applock.LockAvailability
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.source.ContentRepository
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
    val appLock: AppLockSettings = AppLockSettings(),
    val appLockAvailability: LockAvailability = LockAvailability.Unsupported,
    /** The active source can list the people you blocked (Filters & Blocks › Blocked users). */
    val hasBlockedUsersList: Boolean = false,
    /** Links can open in an in-app browser tab here ("Open links in"). */
    val inAppBrowserAvailable: Boolean = false,
)

/** The stored settings, as presenters read them. */
@Composable
internal fun collectSettingsValues(
    settings: SettingsRepository,
    communityPrefs: CommunityPrefsRepository,
    updates: UpdateCheckStatus?,
    appLock: AppLock,
    content: ContentRepository,
): SettingsValues {
    val appearance by settings.appearance.collectAsState(AppearanceSettings())
    val comments by settings.comments.collectAsState(CommentSettings())
    val feed by settings.feed.collectAsState(FeedSettings())
    val defaultFeed by communityPrefs.defaultFeed.collectAsState(DefaultFeed())
    val favorites by communityPrefs.favorites.collectAsState(emptyList())
    val lock by appLock.settings.collectAsState(AppLockSettings())
    // Asked again whenever the lock's settings change; a screen lock set up meanwhile shows on the next visit.
    val availability = remember(lock) { appLock.availability() }
    val capabilities by content.capabilities.collectAsState()
    return SettingsValues(
        appearance = appearance,
        comments = comments,
        feed = feed,
        dynamicColorAvailable = isDynamicColorAvailable,
        defaultFeed = defaultFeed,
        favorites = favorites,
        updates = updates,
        appLock = lock,
        appLockAvailability = availability,
        hasBlockedUsersList = capabilities.hasBlockedUsersList,
        inAppBrowserAvailable = inAppBrowserAvailable,
    )
}
