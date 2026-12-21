package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.api_keys_saved
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.getString

@AssistedInject
class ApiKeysPresenter(
    @Assisted private val navigator: Navigator,
    private val settings: SettingsRepository,
    private val scopes: PresenterScopes,
) : Presenter<ApiKeysState> {

    @CircuitInject(ApiKeysScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): ApiKeysPresenter
    }

    @Composable
    override fun present(): ApiKeysState {
        var saved by remember { mutableStateOf<ApiCredentials?>(null) }
        var draft by remember { mutableStateOf(ApiCredentials()) }
        var message by remember { mutableStateOf<String?>(null) }
        val scope = scopes.rememberScope { message = it.userMessage() }
        scope.LaunchedEffect(Unit) {
            val current = settings.credentials.first()
            saved = current
            draft = current
        }
        return ApiKeysState(draft, isDirty = saved != null && draft != saved, savedMessage = message) { event ->
            when (event) {
                is ApiKeysEvent.Edit -> draft = event.credentials
                ApiKeysEvent.Save -> scope.launch {
                    settings.updateCredentials(draft)
                    saved = draft
                    message = getString(Res.string.api_keys_saved)
                }
                ApiKeysEvent.MessageShown -> message = null
                ApiKeysEvent.Back -> navigator.pop()
            }
        }
    }
}
