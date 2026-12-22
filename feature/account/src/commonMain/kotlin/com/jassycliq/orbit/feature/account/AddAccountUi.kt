package com.jassycliq.orbit.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.jassycliq.orbit.core.designsystem.components.OrbitChoiceGroup
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTextButton
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.designsystem.components.scaffoldPadding
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.account_add
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.feature.account.resources.Res
import com.jassycliq.orbit.feature.account.resources.account_already_there
import com.jassycliq.orbit.feature.account.resources.account_browse_signed_out
import com.jassycliq.orbit.feature.account.resources.account_instance
import com.jassycliq.orbit.feature.account.resources.account_instance_example_lemmy
import com.jassycliq.orbit.feature.account.resources.account_instance_example_piefed
import com.jassycliq.orbit.feature.account.screen.AddAccountScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

/** One page for every service: pick it, then its own way of signing in. */
@CircuitInject(AddAccountScreen::class, AppScope::class)
@Composable
fun AddAccountUi(state: AddAccountState, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(it)
            state.eventSink(AddAccountEvent.DismissError)
        }
    }
    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        snackbar = snackbar,
        topBar = { OrbitTopBar(title = stringResource(DsRes.string.account_add), onNavigate = { state.eventSink(AddAccountEvent.Back) }) },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).scaffoldPadding(padding).imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().verticalScroll(rememberScrollState()).padding(Dimens.pagePadding),
                verticalArrangement = Arrangement.spacedBy(Dimens.space16),
            ) {
                OrbitChoiceGroup(
                    options = SourceKind.entries,
                    selected = state.source,
                    label = { it.label() },
                    modifier = Modifier.fillMaxWidth(),
                    onSelect = { state.eventSink(AddAccountEvent.PickSource(it)) },
                )
                if (state.accountsThere.isNotEmpty()) {
                    Text(
                        stringResource(Res.string.account_already_there, state.accountsThere.joinToString { "u/$it" }),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.hasInstance) {
                    PasswordSignInCard(
                        sourceName = state.source.label(),
                        working = state.isWorking,
                        ready = state.isInstanceSet,
                        fieldsAbove = { InstanceField(state) },
                        onSubmit = { username, password, code -> state.eventSink(AddAccountEvent.SubmitPassword(username, password, code)) },
                    )
                } else {
                    SignedOutCard(
                        sourceName = state.source.label(),
                        working = state.isWorking,
                        canSignIn = state.hasRedditClient,
                        onSignIn = { state.eventSink(AddAccountEvent.SignInOnWebsite) },
                        onOpenKeys = { state.eventSink(AddAccountEvent.OpenApiKeys) },
                    )
                }
                if (state.awaitingPastedUrl) {
                    PasteRedirectCard(working = state.isWorking) { state.eventSink(AddAccountEvent.SubmitRedirectUrl(it)) }
                }
                if (state.accountsThere.isEmpty()) {
                    OrbitTextButton(
                        onClick = { state.eventSink(AddAccountEvent.BrowseSignedOut) },
                        enabled = state.isInstanceSet && !state.isWorking,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        content = { Text(stringResource(Res.string.account_browse_signed_out, state.source.label())) },
                    )
                }
            }
        }
    }
}

@Composable
private fun InstanceField(state: AddAccountState) {
    val example = if (state.source == SourceKind.PieFed) Res.string.account_instance_example_piefed else Res.string.account_instance_example_lemmy
    OrbitTextField(
        value = state.instance,
        onValueChange = { state.eventSink(AddAccountEvent.InstanceChanged(it)) },
        label = stringResource(Res.string.account_instance),
        placeholder = stringResource(example),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )
}
