package com.jassycliq.orbit.feature.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitOutlinedButton
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.feature.link.resources.Res
import com.jassycliq.orbit.feature.link.resources.link_back
import com.jassycliq.orbit.feature.link.resources.link_failed
import com.jassycliq.orbit.feature.link.resources.link_open_in_browser
import com.jassycliq.orbit.feature.link.resources.link_title
import com.jassycliq.orbit.feature.link.screen.LinkScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

@CircuitInject(LinkScreen::class, AppScope::class)
@Composable
fun LinkUi(state: LinkState, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(state.externalUrl) {
        state.externalUrl?.let { url ->
            runCatching { uriHandler.openUri(url) }
            state.eventSink(LinkEvent.ExternalOpened)
        }
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.link_title)) },
                navigationIcon = {
                    OrbitIconButton(
                        onClick = { state.eventSink(LinkEvent.Back) },
                        content = { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.link_back)) },
                    )
                },
            )
        },
    ) { padding ->
        if (state.failed) {
            Column(
                Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.spacedBy(Dimens.space16, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ErrorState(
                    message = stringResource(Res.string.link_failed),
                    onRetry = { state.eventSink(LinkEvent.Retry) },
                    // Sized to its content so the browser button sits right under it.
                    modifier = Modifier.height(IntrinsicSize.Min),
                )
                OrbitOutlinedButton(
                    onClick = { state.eventSink(LinkEvent.OpenInBrowser) },
                    content = { Text(stringResource(Res.string.link_open_in_browser)) },
                )
            }
        } else {
            LoadingState(Modifier.padding(padding))
        }
    }
}
