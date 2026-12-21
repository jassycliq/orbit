package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.data.applock.AppLockSettings
import com.jassycliq.orbit.data.applock.LockAvailability
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings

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
    /** Bytes the media cache holds right now, or null until it's measured. */
    val mediaCacheUsedBytes: Long? = null,
)
