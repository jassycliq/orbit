package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.theme.isDynamicColorAvailable
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject

@AssistedInject
class SettingsPresenter(
    @Assisted private val navigator: Navigator,
    private val settings: SettingsRepository,
    private val communityPrefs: CommunityPrefsRepository,
    private val scopes: PresenterScopes,
) : Presenter<SettingsState> {

    @CircuitInject(SettingsScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): SettingsPresenter
    }

    @Composable
    override fun present(): SettingsState {
        val scope = scopes.rememberScope()
        val appearance by settings.appearance.collectAsState(AppearanceSettings())
        val credentials by settings.credentials.collectAsState(ApiCredentials())
        val comments by settings.comments.collectAsState(CommentSettings())
        val feed by settings.feed.collectAsState(FeedSettings())
        val defaultFeed by communityPrefs.defaultFeed.collectAsState(DefaultFeed())
        val favorites by communityPrefs.favorites.collectAsState(emptyList())
        return SettingsState(appearance, comments, feed, credentials.hasRedditClient, isDynamicColorAvailable, defaultFeed, favorites) { event ->
            when (event) {
                SettingsEvent.OpenApiKeys -> navigator.goTo(ApiKeysScreen)
                is SettingsEvent.SetTheme -> scope.launch { settings.updateAppearance { it.copy(themeMode = event.mode) } }
                is SettingsEvent.SetPostLayout -> scope.launch { settings.updateAppearance { it.copy(postLayout = event.layout) } }
                is SettingsEvent.SetBlurNsfw -> scope.launch { settings.updateAppearance { it.copy(blurNsfw = event.enabled) } }
                is SettingsEvent.SetBlurSpoilers -> scope.launch { settings.updateAppearance { it.copy(blurSpoilers = event.enabled) } }
                is SettingsEvent.SetAutoplayMedia -> scope.launch { settings.updateAppearance { it.copy(autoplayMedia = event.mode) } }
                is SettingsEvent.SetShowMediaProgress -> scope.launch { settings.updateAppearance { it.copy(showMediaProgress = event.enabled) } }
                is SettingsEvent.SetDynamicColor -> scope.launch { settings.updateAppearance { it.copy(dynamicColor = event.enabled) } }
                is SettingsEvent.SetPureBlack -> scope.launch { settings.updateAppearance { it.copy(pureBlack = event.enabled) } }
                is SettingsEvent.SetLongSwipeTrigger -> scope.launch { settings.updateAppearance { it.copy(longSwipeTrigger = event.trigger) } }
                is SettingsEvent.UpdateAppearance -> scope.launch { settings.updateAppearance(event.transform) }
                is SettingsEvent.UpdateComments -> scope.launch { settings.updateComments(event.transform) }
                is SettingsEvent.SetDefaultFeed -> scope.launch { communityPrefs.setDefaultFeed(event.feed) }
                is SettingsEvent.UpdateFeed -> scope.launch { settings.updateFeed(event.transform) }
            }
        }
    }
}
