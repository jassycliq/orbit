package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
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
    private val scopes: PresenterScopes,
) : Presenter<SettingsCategoryState> {
    @Composable
    override fun present(): SettingsCategoryState {
        val scope = scopes.rememberScope()
        val updates = rememberUpdateCheck(updater, scope)
        return SettingsCategoryState(screen.category, screen.inPane, collectSettingsValues(settings, communityPrefs, updates.status)) { event ->
            when (event) {
                SettingsCategoryEvent.Back -> navigator.pop()
                is SettingsCategoryEvent.Change -> scope.launch { applySettingsChange(event.change, settings, communityPrefs) }
                SettingsCategoryEvent.CheckForUpdates -> updates.check()
            }
        }
    }
}
