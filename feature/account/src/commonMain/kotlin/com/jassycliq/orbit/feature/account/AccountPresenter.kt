package com.jassycliq.orbit.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.SignInMethod
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.auth.OAuthLaunchResult
import com.jassycliq.orbit.data.auth.OAuthLauncher
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.account.resources.Res
import com.jassycliq.orbit.feature.account.resources.account_sign_in_failed
import com.jassycliq.orbit.feature.account.resources.account_sign_in_start_failed
import com.jassycliq.orbit.feature.account.screen.AccountScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import org.jetbrains.compose.resources.getString

@AssistedInject
class AccountPresenter(
    @Assisted private val navigator: Navigator,
    private val auth: AuthRepository,
    private val launcher: OAuthLauncher,
    private val source: ContentRepository,
    private val scopes: PresenterScopes,
) : Presenter<AccountState> {

    @CircuitInject(AccountScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(navigator: Navigator): AccountPresenter
    }

    @Composable
    override fun present(): AccountState {
        val authState by auth.authState.collectAsState()
        val accounts by auth.accounts.collectAsState()
        var working by remember { mutableStateOf(false) }
        var awaitingPaste by remember { mutableStateOf(false) }
        var showSwitcher by remember { mutableStateOf(false) }
        var addingAccount by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        val scope = scopes.rememberScope { error = it.userMessage() }

        suspend fun complete(url: String) {
            auth.completeAuthorization(url)
                .onSuccess { awaitingPaste = false }
                .onFailure { error = it.message ?: getString(Res.string.account_sign_in_failed) }
        }

        val capabilities by source.capabilities.collectAsState()
        val status by source.status.collectAsState()
        val sections = ProfileSection.visibleFor(isSelf = true, available = capabilities.profileSections)
        val usesPassword = capabilities.signIn == SignInMethod.Password
        return AccountState(
            auth = authState,
            accounts = accounts,
            isWorking = working,
            awaitingPastedUrl = awaitingPaste,
            showSwitcher = showSwitcher,
            error = error,
            sections = sections,
            source = status.kind,
            signInMethod = capabilities.signIn,
            showPasswordForm = usesPassword && (authState is AuthState.SignedOut || addingAccount),
        ) { event ->
            when (event) {
                AccountEvent.SignIn -> if (usesPassword) {
                    showSwitcher = false
                    addingAccount = true
                } else scope.launch(
                    onError = {
                        error = it.userMessage(Res.string.account_sign_in_start_failed)
                        working = false
                    },
                ) {
                    showSwitcher = false
                    working = true
                    val request = auth.beginAuthorization()
                    when (val result = launcher.launch(request)) {
                        is OAuthLaunchResult.Redirected -> complete(result.url)
                        OAuthLaunchResult.OpenedExternally -> awaitingPaste = true
                        OAuthLaunchResult.Cancelled -> Unit
                    }
                    working = false
                }
                is AccountEvent.SubmitRedirectUrl -> scope.launch {
                    working = true
                    complete(event.url.trim())
                    working = false
                }
                is AccountEvent.SubmitPassword -> scope.launch(onError = { error = it.userMessage(Res.string.account_sign_in_failed); working = false }) {
                    working = true
                    auth.signInWithPassword(event.username, event.password, event.twoFactorCode.ifBlank { null })
                        .onSuccess { addingAccount = false }
                        .onFailure { error = it.message ?: getString(Res.string.account_sign_in_failed) }
                    working = false
                }
                AccountEvent.CancelPasswordForm -> addingAccount = false
                AccountEvent.SignOut -> scope.launch { auth.signOut() }
                AccountEvent.OpenApiKeys -> navigator.goTo(ApiKeysScreen())
                AccountEvent.DismissError -> error = null
                is AccountEvent.OpenSection -> accounts.active?.let { navigator.goTo(ProfileScreen(it, event.section)) }
                AccountEvent.OpenSwitcher -> showSwitcher = true
                AccountEvent.DismissSwitcher -> showSwitcher = false
                is AccountEvent.SwitchAccount -> {
                    showSwitcher = false
                    scope.launch { auth.switchAccount(event.username) }
                }
                is AccountEvent.MoveAccount -> scope.launch { auth.moveAccount(event.from, event.to) }
                is AccountEvent.RemoveAccount -> scope.launch { auth.removeAccount(event.username) }
            }
        }
    }
}
