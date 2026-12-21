package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.mediacache.MediaCache
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.applock.LockDelay
import com.jassycliq.orbit.data.applock.UnlockPrompt
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.app_lock_prompt_off
import com.jassycliq.orbit.feature.settings.resources.app_lock_prompt_on
import org.jetbrains.compose.resources.getString

/** An edit to one of the stored settings, from a category page or from search results. */
sealed interface SettingsChange {
    data class Appearance(val transform: (AppearanceSettings) -> AppearanceSettings) : SettingsChange
    data class Comments(val transform: (CommentSettings) -> CommentSettings) : SettingsChange
    data class Feed(val transform: (FeedSettings) -> FeedSettings) : SettingsChange
    data class SetDefaultFeed(val feed: DefaultFeed) : SettingsChange

    /** Turning the app lock on or off, which asks the user to unlock first. */
    data class AppLockEnabled(val enabled: Boolean) : SettingsChange
    data class AppLockDelay(val delay: LockDelay) : SettingsChange

    /** Settings › Media › Clear media cache: every cached picture, GIF and video. */
    data object ClearMediaCache : SettingsChange
}

/** Where a [SettingsChange] goes. */
internal class SettingsStores(
    val settings: SettingsRepository,
    val communityPrefs: CommunityPrefsRepository,
    val appLock: AppLock,
    val mediaCache: MediaCache,
)

internal suspend fun applySettingsChange(change: SettingsChange, stores: SettingsStores) {
    when (change) {
        is SettingsChange.Appearance -> stores.settings.updateAppearance(change.transform)
        is SettingsChange.Comments -> stores.settings.updateComments(change.transform)
        is SettingsChange.Feed -> stores.settings.updateFeed(change.transform)
        is SettingsChange.SetDefaultFeed -> stores.communityPrefs.setDefaultFeed(change.feed)
        // A cancelled or failed prompt leaves the switch where it was.
        is SettingsChange.AppLockEnabled ->
            stores.appLock.setEnabled(change.enabled, UnlockPrompt(getString(if (change.enabled) Res.string.app_lock_prompt_on else Res.string.app_lock_prompt_off)))
        is SettingsChange.AppLockDelay -> stores.appLock.setRequireAfter(change.delay)
        SettingsChange.ClearMediaCache -> stores.mediaCache.clear()
    }
}
