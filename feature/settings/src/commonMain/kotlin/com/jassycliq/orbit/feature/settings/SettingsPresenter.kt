package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.update.AppUpdater
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.foundation.onNavEvent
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
    private val scopes: PresenterScopes,
) : Presenter<SettingsState> {
    @Composable
    override fun present(): SettingsState {
        val scope = scopes.rememberScope()
        val updates = rememberUpdateCheck(updater, scope)
        val credentials by settings.credentials.collectAsState(ApiCredentials())
        var selected by rememberSaveable { mutableStateOf<Screen?>(null) }
        var query by rememberSaveable { mutableStateOf("") }
        fun open(page: Screen, pane: Screen, inline: Boolean) {
            if (inline) selected = pane else navigator.goTo(page)
        }
        return SettingsState(credentials.hasRedditClient, selected, query, collectSettingsValues(settings, communityPrefs, updates.status)) { event ->
            when (event) {
                is SettingsEvent.OpenApiKeys -> open(ApiKeysScreen(), ApiKeysScreen(inPane = true), event.inline)
                is SettingsEvent.OpenCategory ->
                    open(SettingsCategoryScreen(event.category), SettingsCategoryScreen(event.category, inPane = true), event.inline)
                is SettingsEvent.PaneNavigation ->
                    if (event.event is NavEvent.Pop) selected = null else navigator.onNavEvent(event.event)
                is SettingsEvent.Search -> query = event.query
                is SettingsEvent.Change -> scope.launch { applySettingsChange(event.change, settings, communityPrefs) }
                SettingsEvent.CheckForUpdates -> updates.check()
            }
        }
    }
}
