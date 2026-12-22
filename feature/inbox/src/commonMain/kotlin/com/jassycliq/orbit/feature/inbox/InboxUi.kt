package com.jassycliq.orbit.feature.inbox

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.OrbitListDetail
import com.jassycliq.orbit.core.designsystem.components.ScrollToTopEffect
import com.jassycliq.orbit.feature.inbox.resources.Res
import com.jassycliq.orbit.feature.inbox.resources.inbox_pick_message
import com.jassycliq.orbit.feature.inbox.screen.InboxScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.CircuitContent
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

/**
 * The Inbox tab. Signed out it's a sign-in splash. Signed in it's the mailbox list; on expanded windows
 * the opened conversation or reply's post shows in a detail pane beside it, like the feed.
 */
@CircuitInject(InboxScreen::class, AppScope::class)
@Composable
fun InboxUi(state: InboxState, modifier: Modifier = Modifier) {
    if (!state.isSignedIn) {
        SignedOutInbox(onSignIn = { state.eventSink(InboxEvent.SignIn) }, modifier = modifier)
        return
    }
    val listState = rememberLazyListState()
    // Re-tapping the tab or tapping the top bar scrolls this list to the top (and back).
    ScrollToTopEffect(listState)

    OrbitListDetail(
        detail = state.selected,
        onCloseDetail = { state.eventSink(InboxEvent.CloseDetail) },
        emptyText = stringResource(Res.string.inbox_pick_message),
        modifier = modifier,
        list = { twoPane -> InboxListPane(state = state, listState = listState, twoPane = twoPane) },
        detailContent = { selected -> CircuitContent(screen = selected, onNavEvent = { state.eventSink(InboxEvent.PaneNavigation(it)) }) },
    )

    state.replyingTo?.let { target ->
        ReplySheet(
            target = target,
            sending = state.isSendingReply,
            onSend = { state.eventSink(InboxEvent.SendReply(it)) },
            onDismiss = { state.eventSink(InboxEvent.CancelReply) },
        )
    }
}
