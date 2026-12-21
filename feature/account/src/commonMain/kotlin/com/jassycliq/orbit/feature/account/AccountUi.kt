package com.jassycliq.orbit.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.AccountSwitcherSheet
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingIndicator
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.feature.account.resources.Res
import com.jassycliq.orbit.feature.account.resources.account_title
import com.jassycliq.orbit.feature.account.screen.AccountScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

@CircuitInject(AccountScreen::class, AppScope::class)
@Composable
fun AccountUi(state: AccountState, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(it)
            state.eventSink(AccountEvent.DismissError)
        }
    }
    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        snackbar = snackbar,
        topBar = {
            OrbitTopBar(
                title = (state.auth as? AuthState.SignedIn)?.let { "u/${it.username}" } ?: stringResource(Res.string.account_title),
                size = OrbitTopBarSize.Large,
            )
        },
    ) { padding ->
        if (state.showSwitcher) {
            AccountSwitcherSheet(
                accounts = state.accounts,
                onDismiss = { state.eventSink(AccountEvent.DismissSwitcher) },
                onSwitch = { state.eventSink(AccountEvent.SwitchAccount(it)) },
                onAdd = { state.eventSink(AccountEvent.SignIn) },
                onMove = { from, to -> state.eventSink(AccountEvent.MoveAccount(from, to)) },
                onRemove = { state.eventSink(AccountEvent.RemoveAccount(it)) },
            )
        }
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = Dimens.contentMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.pagePadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.space16),
            ) {
                val sourceName = state.source.label()
                val signedIn = state.auth is AuthState.SignedIn
                if (state.showPasswordForm) {
                    PasswordSignInCard(
                        sourceName = sourceName,
                        working = state.isWorking,
                        onCancel = if (signedIn) ({ state.eventSink(AccountEvent.CancelPasswordForm) }) else null,
                        onOpenKeys = { state.eventSink(AccountEvent.OpenApiKeys) },
                    ) { username, password, code -> state.eventSink(AccountEvent.SubmitPassword(username, password, code)) }
                }
                when (val auth = state.auth) {
                    is AuthState.SignedIn -> {
                        SignedInCard(auth.username, state.accounts.usernames.size) { state.eventSink(AccountEvent.OpenSwitcher) }
                        ProfileSectionsCard(state.sections) { state.eventSink(AccountEvent.OpenSection(it)) }
                        if (state.isWorking) OrbitLoadingIndicator()
                    }
                    AuthState.SignedOut -> if (!state.showPasswordForm) SignedOutCard(
                        sourceName = sourceName,
                        working = state.isWorking,
                        onSignIn = { state.eventSink(AccountEvent.SignIn) },
                        onOpenKeys = { state.eventSink(AccountEvent.OpenApiKeys) },
                    )
                }
                if (state.awaitingPastedUrl) {
                    PasteRedirectCard(working = state.isWorking) { state.eventSink(AccountEvent.SubmitRedirectUrl(it)) }
                }
            }
        }
    }
}
