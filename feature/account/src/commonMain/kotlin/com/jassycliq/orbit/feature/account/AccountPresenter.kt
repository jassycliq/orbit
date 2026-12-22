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
import com.jassycliq.orbit.core.model.AccountChange
import com.jassycliq.orbit.data.auth.AccountDirectory
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.account.resources.Res
import com.jassycliq.orbit.feature.account.resources.account_sign_in_failed
import com.jassycliq.orbit.feature.account.resources.account_sign_in_start_failed
import com.jassycliq.orbit.feature.account.screen.AccountScreen
import com.jassycliq.orbit.feature.account.screen.AddAccountScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.getString

@CircuitInject(AccountScreen::class, AppScope::class)
@Inject
class AccountPresenter(
    private val navigator: Navigator,
    private val auth: AuthRepository,
    private val directory: AccountDirectory,
    private val website: WebsiteSignIn,
    private val source: ContentRepository,
    private val scopes: PresenterScopes,
) : Presenter<AccountState> {
    @Composable
    override fun present(): AccountState {
        val authState by auth.authState.collectAsState()
        val accounts by auth.accounts.collectAsState()
        val allAccounts by directory.accounts.collectAsState()
        var working by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var pendingSignIn by rememberRetained { mutableStateOf<WebsiteSignIn.Pending?>(null) }
        var showSwitcher by rememberRetained { mutableStateOf(false) }
        var error by rememberRetained { mutableStateOf<String?>(null) }
        val scope = scopes.rememberScope { error = it.userMessage() }

        val capabilities by source.capabilities.collectAsState()
        val status by source.status.collectAsState()
        val sections = ProfileSection.visibleFor(isSelf = true, available = capabilities.profileSections)
        val usesPassword = capabilities.signIn == SignInMethod.Password
        return AccountState(
            auth = authState,
            allAccounts = allAccounts,
            isWorking = working,
            awaitingPastedUrl = pendingSignIn != null,
            showSwitcher = showSwitcher,
            error = error,
            sections = sections,
            source = status.kind,
            signInMethod = capabilities.signIn,
            showPasswordForm = usesPassword && authState is AuthState.SignedOut,
        ) { event ->
            when (event) {
                AccountEvent.SignIn -> scope.launch(
                    onError = {
                        error = it.userMessage(Res.string.account_sign_in_start_failed)
                        working = false
                    },
                ) {
                    working = true
                    pendingSignIn = (website.start(status.kind) as? WebsiteSignIn.Outcome.NeedsUrl)?.pending
                    working = false
                }
                is AccountEvent.SubmitRedirectUrl -> scope.launch(onError = { error = it.userMessage(Res.string.account_sign_in_failed); working = false }) {
                    working = true
                    pendingSignIn?.let { website.finish(it, event.url.trim()) }
                    pendingSignIn = null
                    working = false
                }
                is AccountEvent.SubmitPassword -> scope.launch(onError = { error = it.userMessage(Res.string.account_sign_in_failed); working = false }) {
                    working = true
                    auth.signInWithPassword(event.username, event.password, event.twoFactorCode.ifBlank { null })
                        .onFailure { error = it.message ?: getString(Res.string.account_sign_in_failed) }
                    working = false
                }
                AccountEvent.SignOut -> scope.launch { auth.signOut() }
                AccountEvent.OpenApiKeys -> navigator.goTo(ApiKeysScreen())
                AccountEvent.DismissError -> error = null
                is AccountEvent.OpenSection -> accounts.active?.let { navigator.goTo(ProfileScreen(it, event.section)) }
                AccountEvent.OpenSwitcher -> showSwitcher = true
                AccountEvent.DismissSwitcher -> showSwitcher = false
                is AccountEvent.ChangeAccount -> {
                    if (event.change is AccountChange.SwitchTo) showSwitcher = false
                    scope.launch { directory.apply(event.change) }
                }
                AccountEvent.AddAccount -> {
                    showSwitcher = false
                    navigator.goTo(AddAccountScreen)
                }
            }
        }
    }
}
