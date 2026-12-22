package com.jassycliq.orbit.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AccountDirectory
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.feature.account.resources.Res
import com.jassycliq.orbit.feature.account.resources.account_sign_in_failed
import com.jassycliq.orbit.feature.account.screen.AddAccountScreen
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.getString

@CircuitInject(AddAccountScreen::class, AppScope::class)
@Inject
class AddAccountPresenter(
    private val navigator: Navigator,
    private val directory: AccountDirectory,
    private val website: WebsiteSignIn,
    private val settings: SettingsRepository,
    private val scopes: PresenterScopes,
) : Presenter<AddAccountState> {
    @Composable
    override fun present(): AddAccountState {
        val credentials by settings.credentials.collectAsRetainedState(ApiCredentials())
        val accounts by directory.accounts.collectAsState()
        // Until picked or typed here, the service in use and each service's server as last set.
        var pickedSource by rememberSaveable { mutableStateOf<SourceKind?>(null) }
        var typedInstance by rememberSaveable { mutableStateOf<String?>(null) }
        val source = pickedSource ?: credentials.source
        val instance = typedInstance ?: credentials.instanceFor(source)
        var working by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var pendingSignIn by rememberRetained { mutableStateOf<WebsiteSignIn.Pending?>(null) }
        var error by rememberRetained { mutableStateOf<String?>(null) }
        val scope = scopes.rememberScope {
            error = it.userMessage(Res.string.account_sign_in_failed)
            working = false
        }

        fun follow(outcome: WebsiteSignIn.Outcome) {
            pendingSignIn = (outcome as? WebsiteSignIn.Outcome.NeedsUrl)?.pending
            if (outcome == WebsiteSignIn.Outcome.Added) navigator.pop()
        }

        return AddAccountState(
            source = source,
            instance = instance,
            hasRedditClient = credentials.hasRedditClient,
            accountsThere = accounts.accountsOn(source, instance).map { it.username },
            isWorking = working,
            awaitingPastedUrl = pendingSignIn != null,
            error = error,
        ) { event ->
            when (event) {
                is AddAccountEvent.PickSource -> {
                    pickedSource = event.source
                    typedInstance = null
                    pendingSignIn = null
                }
                is AddAccountEvent.InstanceChanged -> typedInstance = event.instance
                is AddAccountEvent.SubmitPassword -> scope.launch {
                    working = true
                    directory.signInWithPassword(source, instance, event.username, event.password, event.twoFactorCode.ifBlank { null })
                        .onSuccess { navigator.pop() }
                        .onFailure { error = it.message ?: getString(Res.string.account_sign_in_failed) }
                    working = false
                }
                AddAccountEvent.SignInOnWebsite -> scope.launch {
                    working = true
                    follow(website.start(source))
                    working = false
                }
                is AddAccountEvent.SubmitRedirectUrl -> scope.launch {
                    working = true
                    pendingSignIn?.let { follow(website.finish(it, event.url.trim())) }
                    working = false
                }
                AddAccountEvent.BrowseSignedOut -> scope.launch {
                    working = true
                    directory.browse(source, instance)
                    working = false
                    navigator.pop()
                }
                AddAccountEvent.OpenApiKeys -> navigator.goTo(ApiKeysScreen())
                AddAccountEvent.DismissError -> error = null
                AddAccountEvent.Back -> navigator.pop()
            }
        }
    }
}
