package com.jassycliq.orbit.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.auth.OAuthLaunchResult
import com.jassycliq.orbit.data.auth.OAuthLauncher
import com.jassycliq.orbit.feature.account.screen.AccountScreen
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@AssistedInject
class AccountPresenter(
    @Assisted private val navigator: Navigator,
    private val auth: AuthRepository,
    private val launcher: OAuthLauncher,
) : Presenter<AccountState> {

    @CircuitInject(AccountScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): AccountPresenter
    }

    @Composable
    override fun present(): AccountState {
        val scope = rememberCoroutineScope()
        val authState by auth.authState.collectAsState()
        var working by remember { mutableStateOf(false) }
        var awaitingPaste by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }

        suspend fun complete(url: String) {
            auth.completeAuthorization(url)
                .onSuccess { awaitingPaste = false }
                .onFailure { error = it.message ?: "Sign-in failed." }
        }

        return AccountState(authState, working, awaitingPaste, error) { event ->
            when (event) {
                AccountEvent.SignIn -> scope.launch {
                    working = true
                    try {
                        val request = auth.beginAuthorization()
                        when (val result = launcher.launch(request)) {
                            is OAuthLaunchResult.Redirected -> complete(result.url)
                            OAuthLaunchResult.OpenedExternally -> awaitingPaste = true
                            OAuthLaunchResult.Cancelled -> Unit
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = e.message ?: "Couldn't start sign-in."
                    } finally {
                        working = false
                    }
                }
                is AccountEvent.SubmitRedirectUrl -> scope.launch {
                    working = true
                    complete(event.url.trim())
                    working = false
                }
                AccountEvent.SignOut -> scope.launch { auth.signOut() }
                AccountEvent.OpenApiKeys -> navigator.goTo(ApiKeysScreen)
                AccountEvent.DismissError -> error = null
            }
        }
    }
}
