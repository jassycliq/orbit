package com.jassycliq.orbit.feature.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.orbitSharedElement
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_back
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.navigation.MessageSubjectKey
import com.jassycliq.orbit.feature.inbox.resources.Res
import com.jassycliq.orbit.feature.inbox.resources.inbox_message
import com.jassycliq.orbit.feature.inbox.resources.inbox_with_user
import com.jassycliq.orbit.feature.inbox.screen.MessageThreadScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

/** A private-message conversation as a chat: bubbles, newest at the bottom, reply bar above the keyboard. */
@CircuitInject(MessageThreadScreen::class, AppScope::class)
@Composable
fun MessageThreadUi(state: MessageThreadState, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(MessageThreadEvent.MessageShown)
        }
    }
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) listState.animateScrollToItem(state.messages.lastIndex)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.subject.ifBlank { stringResource(Res.string.inbox_message) },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            // Where the inbox row's subject lands.
                            modifier = Modifier.orbitSharedElement(MessageSubjectKey(state.threadId), shape = null),
                        )
                        state.partner?.let {
                            Text(
                                stringResource(Res.string.inbox_with_user, it),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    OrbitIconButton(
                        onClick = { state.eventSink(MessageThreadEvent.Back) },
                        content = { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(DsRes.string.action_back)) },
                    )
                },
            )
        },
        bottomBar = {
            if (state.error == null && !state.isLoading) {
                MessageReplyBar(
                    sending = state.isSending,
                    onSend = { text, onSent -> state.eventSink(MessageThreadEvent.Send(text, onSent)) },
                    modifier = Modifier.navigationBarsPadding().imePadding(),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.isLoading -> LoadingState(Modifier.padding(padding))
            state.error != null ->
                ErrorState(state.error, onRetry = { state.eventSink(MessageThreadEvent.Refresh) }, modifier = Modifier.padding(padding))
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
                contentPadding = PaddingValues(Dimens.space16),
                verticalArrangement = Arrangement.spacedBy(Dimens.space8),
            ) {
                items(state.messages, key = { it.ref.key }) { msg ->
                    MessageBubble(
                        message = msg,
                        mine = state.me != null && msg.author.equals(state.me, ignoreCase = true),
                        onMarkUnread = { state.eventSink(MessageThreadEvent.MarkUnread(msg)) },
                        modifier = Modifier.fillMaxWidth().widthIn(max = Dimens.contentMaxWidth),
                    )
                }
            }
        }
    }
}
