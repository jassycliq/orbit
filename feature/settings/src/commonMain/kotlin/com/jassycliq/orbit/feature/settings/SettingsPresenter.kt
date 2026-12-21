package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.mediacache.MediaCache
import com.jassycliq.orbit.core.designsystem.theme.isDynamicColorAvailable
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.applock.AppLockSettings
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.settings.screen.BlockedUsersScreen
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.update.AppUpdater
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.foundation.onNavEvent
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject

@CircuitInject(SettingsScreen::class, AppScope::class)
@Inject
class SettingsPresenter(
    private val navigator: Navigator,
    private val settings: SettingsRepository,
    private val communityPrefs: CommunityPrefsRepository,
    private val updater: AppUpdater,
    private val appLock: AppLock,
    private val content: ContentRepository,
    private val scopes: PresenterScopes,
    private val mediaCache: MediaCache,
) : Presenter<SettingsState> {
    @Composable
    override fun present(): SettingsState {
        val scope = scopes.rememberScope()
        val updates = rememberUpdateCheck(updater, scope)
        val credentials by settings.credentials.collectAsRetainedState(ApiCredentials())
        var selected by rememberSaveable { mutableStateOf<Screen?>(null) }
        var query by rememberSaveable { mutableStateOf("") }
        fun open(page: Screen, pane: Screen, inline: Boolean) {
            if (inline) selected = pane else navigator.goTo(page)
        }
        val stores = SettingsStores(settings, communityPrefs, appLock, mediaCache)
        val values = collectSettingsValues(settings, communityPrefs, updates.status, appLock, content, mediaCache)
        return SettingsState(credentials.hasRedditClient, selected, query, values) { event ->
            when (event) {
                is SettingsEvent.OpenApiKeys -> open(ApiKeysScreen(), ApiKeysScreen(inPane = true), event.inline)
                is SettingsEvent.OpenCategory ->
                    open(SettingsCategoryScreen(event.category), SettingsCategoryScreen(event.category, inPane = true), event.inline)
                is SettingsEvent.PaneNavigation ->
                    if (event.event is NavEvent.Pop) selected = null else navigator.onNavEvent(event.event)
                is SettingsEvent.Search -> query = event.query
                is SettingsEvent.Change -> scope.launch { applySettingsChange(event.change, stores) }
                SettingsEvent.OpenBlockedUsers -> navigator.goTo(BlockedUsersScreen)
                SettingsEvent.CheckForUpdates -> updates.check()
            }
        }
    }
}

/**
 * The stored settings, as presenters read them. Retained, so a settings page that comes back from the back stack
 * shows the stored values from its first frame instead of the defaults.
 */
@Composable
internal fun collectSettingsValues(
    settings: SettingsRepository,
    communityPrefs: CommunityPrefsRepository,
    updates: UpdateCheckStatus?,
    appLock: AppLock,
    content: ContentRepository,
    mediaCache: MediaCache,
): SettingsValues {
    val appearance by settings.appearance.collectAsRetainedState(AppearanceSettings())
    val comments by settings.comments.collectAsRetainedState(CommentSettings())
    val feed by settings.feed.collectAsRetainedState(FeedSettings())
    val defaultFeed by communityPrefs.defaultFeed.collectAsRetainedState(DefaultFeed())
    val favorites by communityPrefs.favorites.collectAsRetainedState(emptyList())
    val lock by appLock.settings.collectAsRetainedState(AppLockSettings())
    // Asked again whenever the lock's settings change; a screen lock set up meanwhile shows on the next visit.
    val availability = remember(lock) { appLock.availability() }
    val capabilities by content.capabilities.collectAsState()
    // Measured whenever a settings page shows (and again after Clear media cache); the cache grows as media loads.
    val mediaCacheUsed by mediaCache.usage.collectAsState()
    LaunchedEffect(mediaCache) { mediaCache.measure() }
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
        mediaCacheUsedBytes = mediaCacheUsed,
    )
}
