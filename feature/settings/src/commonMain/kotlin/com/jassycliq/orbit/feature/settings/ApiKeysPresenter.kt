package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.api_keys_saved
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.getString

@CircuitInject(ApiKeysScreen::class, AppScope::class)
@Inject
class ApiKeysPresenter(
    private val screen: ApiKeysScreen,
    private val navigator: Navigator,
    private val settings: SettingsRepository,
    private val scopes: PresenterScopes,
    @AppCoroutineScope private val appScope: CoroutineScope,
) : Presenter<ApiKeysState> {
    @Composable
    override fun present(): ApiKeysState {
        var saved by rememberRetained { mutableStateOf<ApiCredentials?>(null) }
        var draft by rememberRetained { mutableStateOf(ApiCredentials()) }
        var message by rememberRetained { mutableStateOf<String?>(null) }
        val scope = scopes.rememberScope { message = it.userMessage() }
        scope.LaunchedRetainedEffect(Unit) {
            val current = settings.credentials.first()
            // Draft first: `saved` is what marks the screen loaded, so the form never shows the empty default.
            draft = current
            saved = current
        }
        return ApiKeysState(
            draft = draft,
            isDirty = saved != null && draft != saved,
            savedMessage = message,
            isLoaded = saved != null,
            inPane = screen.inPane,
        ) { event ->
            when (event) {
                is ApiKeysEvent.Edit -> draft = event.credentials
                ApiKeysEvent.Save -> {
                    val toSave = draft
                    // The write runs in the app scope so backing out right after Save doesn't cancel it; this
                    // screen only waits for it (failures still reach its handler through await).
                    val write = appScope.async { settings.updateCredentials(toSave) }
                    scope.launch {
                        write.await()
                        saved = toSave
                        message = getString(Res.string.api_keys_saved)
                    }
                }
                ApiKeysEvent.MessageShown -> message = null
                ApiKeysEvent.Back -> navigator.pop()
            }
        }
    }
}
