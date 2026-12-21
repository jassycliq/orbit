package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.theme.isDynamicColorAvailable
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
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
        val appearance by settings.appearance.collectAsState(AppearanceSettings())
        val comments by settings.comments.collectAsState(CommentSettings())
        val feed by settings.feed.collectAsState(FeedSettings())
        return SettingsCategoryState(screen.category, screen.inPane, appearance, comments, feed, isDynamicColorAvailable) { event ->
            when (event) {
                SettingsCategoryEvent.Back -> navigator.pop()
                is SettingsCategoryEvent.SetTheme -> scope.launch { settings.updateAppearance { it.copy(themeMode = event.mode) } }
                is SettingsCategoryEvent.SetPostLayout -> scope.launch { settings.updateAppearance { it.copy(postLayout = event.layout) } }
                is SettingsCategoryEvent.SetBlurNsfw -> scope.launch { settings.updateAppearance { it.copy(blurNsfw = event.enabled) } }
                is SettingsCategoryEvent.SetBlurSpoilers -> scope.launch { settings.updateAppearance { it.copy(blurSpoilers = event.enabled) } }
                is SettingsCategoryEvent.SetAutoplayMedia -> scope.launch { settings.updateAppearance { it.copy(autoplayMedia = event.mode) } }
                is SettingsCategoryEvent.SetShowMediaProgress -> scope.launch { settings.updateAppearance { it.copy(showMediaProgress = event.enabled) } }
                is SettingsCategoryEvent.SetDynamicColor -> scope.launch { settings.updateAppearance { it.copy(dynamicColor = event.enabled) } }
                is SettingsCategoryEvent.SetPureBlack -> scope.launch { settings.updateAppearance { it.copy(pureBlack = event.enabled) } }
                is SettingsCategoryEvent.SetLongSwipeTrigger -> scope.launch { settings.updateAppearance { it.copy(longSwipeTrigger = event.trigger) } }
                is SettingsCategoryEvent.UpdateAppearance -> scope.launch { settings.updateAppearance(event.transform) }
                is SettingsCategoryEvent.UpdateComments -> scope.launch { settings.updateComments(event.transform) }
                is SettingsCategoryEvent.UpdateFeed -> scope.launch { settings.updateFeed(event.transform) }
            }
        }
    }
}
