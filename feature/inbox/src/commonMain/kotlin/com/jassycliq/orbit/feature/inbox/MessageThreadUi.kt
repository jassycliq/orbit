package com.jassycliq.orbit.feature.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.orbitSharedElement
import com.jassycliq.orbit.core.designsystem.components.orbitSharedPage
import com.jassycliq.orbit.core.designsystem.components.scaffoldPadding
import com.jassycliq.orbit.core.designsystem.theme.BodyPhase
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.core.navigation.MessageSubjectKey
import com.jassycliq.orbit.core.navigation.MessageThreadKey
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
    // Opening a thread lands on the newest message at once; only a message added after that scrolls into view.
    val shownCount = remember { intArrayOf(0) }
    LaunchedEffect(state.messages.size) {
        val count = state.messages.size
        when {
            count == 0 -> Unit
            shownCount[0] == 0 -> listState.scrollToItem(count - 1)
            count > shownCount[0] -> listState.animateScrollToItem(count - 1)
        }
        shownCount[0] = count
    }

    OrbitScaffold(
        modifier = modifier.fillMaxSize().orbitSharedPage(MessageThreadKey(state.threadId)),
        snackbar = snackbar,
        topBar = {
            OrbitTopBar(
                title = state.subject.ifBlank { stringResource(Res.string.inbox_message) },
                subtitle = state.partner?.let { stringResource(Res.string.inbox_with_user, it) },
                // Where the inbox row's subject lands.
                titleModifier = Modifier.orbitSharedElement(MessageSubjectKey(state.threadId), shape = null),
                onNavigate = { state.eventSink(MessageThreadEvent.Back) },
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
    ) { padding ->
        val phase = when {
            state.isLoading -> BodyPhase.Loading
            state.error != null -> BodyPhase.Error
            else -> BodyPhase.Content
        }
        OrbitCrossfade(phase) { shown ->
            when (shown) {
                BodyPhase.Loading -> LoadingState(Modifier.scaffoldPadding(padding))
                BodyPhase.Error ->
                    ErrorState(state.error.orEmpty(), onRetry = { state.eventSink(MessageThreadEvent.Refresh) }, modifier = Modifier.scaffoldPadding(padding))
                BodyPhase.Content -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).scaffoldPadding(padding),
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
}
