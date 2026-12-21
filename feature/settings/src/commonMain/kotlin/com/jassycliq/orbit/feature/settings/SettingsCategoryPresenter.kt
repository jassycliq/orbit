package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.mediacache.MediaCache
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.settings.screen.BlockedUsersScreen
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.update.AppUpdater
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject

@CircuitInject(SettingsCategoryScreen::class, AppScope::class)
@Inject
class SettingsCategoryPresenter(
    private val screen: SettingsCategoryScreen,
    private val navigator: Navigator,
    private val settings: SettingsRepository,
    private val communityPrefs: CommunityPrefsRepository,
    private val updater: AppUpdater,
    private val appLock: AppLock,
    private val content: ContentRepository,
    private val scopes: PresenterScopes,
    private val mediaCache: MediaCache,
) : Presenter<SettingsCategoryState> {
    @Composable
    override fun present(): SettingsCategoryState {
        val scope = scopes.rememberScope()
        val updates = rememberUpdateCheck(updater, scope)
        val stores = SettingsStores(settings, communityPrefs, appLock, mediaCache)
        val values = collectSettingsValues(settings, communityPrefs, updates.status, appLock, content, mediaCache)
        return SettingsCategoryState(screen.category, screen.inPane, values) { event ->
            when (event) {
                SettingsCategoryEvent.Back -> navigator.pop()
                is SettingsCategoryEvent.Change -> scope.launch { applySettingsChange(event.change, stores) }
                SettingsCategoryEvent.OpenBlockedUsers -> navigator.goTo(BlockedUsersScreen)
                SettingsCategoryEvent.CheckForUpdates -> updates.check()
            }
        }
    }
}
