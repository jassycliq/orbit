package com.jassycliq.orbit.feature.inbox

import com.jassycliq.orbit.core.keyboard.ListCommands
import com.jassycliq.orbit.core.keyboard.NestedKeyCommands
import com.jassycliq.orbit.core.keyboard.keyboardPane
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.ScrollToTopEffect
import com.jassycliq.orbit.core.designsystem.components.DetailPaneContent
import com.jassycliq.orbit.core.designsystem.components.LocalWindowAdaptiveInfo
import com.jassycliq.orbit.core.designsystem.theme.Dimens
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
    val directive = calculatePaneScaffoldDirective(LocalWindowAdaptiveInfo.current)
        .let { it.copy(horizontalPartitionSpacerSize = Dimens.space8) }
    val twoPane = directive.maxHorizontalPartitions > 1
    val paneNavigator = rememberListDetailPaneScaffoldNavigator(scaffoldDirective = directive)
    val listState = rememberLazyListState()
    // Re-tapping the tab or tapping the top bar scrolls this list to the top (and back).
    ScrollToTopEffect(listState)

    LaunchedEffect(state.selected, twoPane) {
        if (state.selected != null && twoPane) {
            paneNavigator.navigateTo(ListDetailPaneScaffoldRole.Detail)
        } else if (paneNavigator.canNavigateBack()) {
            paneNavigator.navigateBack()
        }
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ListDetailPaneScaffold(
            directive = directive,
            scaffoldState = paneNavigator.scaffoldState,
            listPane = {
                AnimatedPane(modifier = Modifier.keyboardPane(), content = { InboxListPane(state = state, listState = listState, twoPane = twoPane) })
            },
            detailPane = {
                AnimatedPane(modifier = Modifier.keyboardPane()) {
                    // Each newly picked conversation crossfades in while its subject flies in from its row.
                    DetailPaneContent(state.selected) { selected ->
                        if (selected != null) {
                            // List keys stay with the list beside the pane; the rest go to the pane.
                            NestedKeyCommands(leaveToParents = ListCommands) {
                                CircuitContent(
                                    screen = selected,
                                    onNavEvent = { state.eventSink(InboxEvent.PaneNavigation(it)) },
                                )
                            }
                        } else {
                            Box(
                                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    stringResource(Res.string.inbox_pick_message),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
        )
    }

    state.replyingTo?.let { target ->
        ReplySheet(
            target = target,
            sending = state.isSendingReply,
            onSend = { state.eventSink(InboxEvent.SendReply(it)) },
            onDismiss = { state.eventSink(InboxEvent.CancelReply) },
        )
    }
}
