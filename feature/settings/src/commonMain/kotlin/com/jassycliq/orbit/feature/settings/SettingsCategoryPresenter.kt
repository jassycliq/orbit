package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject

@AssistedInject
class SettingsCategoryPresenter(
    @Assisted private val screen: SettingsCategoryScreen,
    @Assisted private val navigator: Navigator,
    private val settings: SettingsRepository,
    private val communityPrefs: CommunityPrefsRepository,
    private val scopes: PresenterScopes,
) : Presenter<SettingsCategoryState> {

    @CircuitInject(SettingsCategoryScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: SettingsCategoryScreen, navigator: Navigator): SettingsCategoryPresenter
    }

    @Composable
    override fun present(): SettingsCategoryState {
        val scope = scopes.rememberScope()
        return SettingsCategoryState(screen.category, screen.inPane, collectSettingsValues(settings, communityPrefs)) { event ->
            when (event) {
                SettingsCategoryEvent.Back -> navigator.pop()
                is SettingsCategoryEvent.Change -> scope.launch { applySettingsChange(event.change, settings, communityPrefs) }
            }
        }
    }
}
