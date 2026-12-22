package com.jassycliq.orbit.feature.inbox

import com.jassycliq.orbit.core.designsystem.components.swipeActionOf
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.model.SwipeList
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import com.jassycliq.orbit.core.designsystem.components.keyboardCursor
import com.jassycliq.orbit.core.designsystem.components.rememberKeyboardList
import com.jassycliq.orbit.core.keyboard.KeyCommand
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.EmptyState
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.OrbitBottomSheet
import com.jassycliq.orbit.core.designsystem.components.OrbitButton
import com.jassycliq.orbit.core.designsystem.components.OrbitDivider
import com.jassycliq.orbit.core.designsystem.components.OrbitDividerStyle
import com.jassycliq.orbit.core.designsystem.components.OrbitTabRow
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingRow
import com.jassycliq.orbit.core.designsystem.components.OrbitPullToRefresh
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTextButton
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
import com.jassycliq.orbit.core.designsystem.components.SharedRow
import com.jassycliq.orbit.core.designsystem.components.SharedRowElement
import com.jassycliq.orbit.core.designsystem.components.SwipeAction
import com.jassycliq.orbit.core.designsystem.components.SwipeActions
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.components.throttledClickable
import com.jassycliq.orbit.core.designsystem.components.tint
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_cancel
import com.jassycliq.orbit.core.designsystem.resources.action_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_mark_read
import com.jassycliq.orbit.core.designsystem.resources.action_mark_unread
import com.jassycliq.orbit.core.designsystem.resources.action_refresh
import com.jassycliq.orbit.core.designsystem.resources.action_reply
import com.jassycliq.orbit.core.designsystem.resources.action_send
import com.jassycliq.orbit.core.designsystem.resources.action_upvote
import com.jassycliq.orbit.core.designsystem.theme.BodyPhase
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.core.designsystem.theme.animateListItem
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceFeature
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.core.model.relativeAge
import com.jassycliq.orbit.core.navigation.MessageSubjectKey
import com.jassycliq.orbit.core.navigation.MessageThreadKey
import com.jassycliq.orbit.feature.inbox.resources.Res
import com.jassycliq.orbit.feature.inbox.resources.inbox_all_caught_up
import com.jassycliq.orbit.feature.inbox.resources.inbox_empty_box
import com.jassycliq.orbit.feature.inbox.resources.inbox_empty_unread
import com.jassycliq.orbit.feature.inbox.resources.inbox_empty_unread_message
import com.jassycliq.orbit.feature.inbox.resources.inbox_kind_comment_reply
import com.jassycliq.orbit.feature.inbox.resources.inbox_kind_mention
import com.jassycliq.orbit.feature.inbox.resources.inbox_kind_message
import com.jassycliq.orbit.feature.inbox.resources.inbox_kind_post_reply
import com.jassycliq.orbit.feature.inbox.resources.inbox_mark_all_read
import com.jassycliq.orbit.feature.inbox.resources.inbox_points
import com.jassycliq.orbit.feature.inbox.resources.inbox_reply_placeholder
import com.jassycliq.orbit.feature.inbox.resources.inbox_reply_to
import com.jassycliq.orbit.feature.inbox.resources.inbox_sign_in
import com.jassycliq.orbit.feature.inbox.resources.inbox_signed_out_message
import com.jassycliq.orbit.feature.inbox.resources.inbox_signed_out_title
import com.jassycliq.orbit.feature.inbox.resources.inbox_to_user
import com.jassycliq.orbit.feature.inbox.resources.inbox_unread_count
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun InboxListPane(state: InboxState, listState: LazyListState, twoPane: Boolean, modifier: Modifier = Modifier) {
    // Hardware keyboard: ↓/↑ walk the messages and Return opens one (in the detail pane on wide windows).
    val keyboard = rememberKeyboardList(
        listState = listState,
        rows = 0 until state.items.size,
        onOpen = { row -> state.items.getOrNull(row)?.let { state.eventSink(InboxEvent.Open(it, inline = twoPane)) } },
        onCommand = { command -> command == KeyCommand.Refresh && true.also { state.eventSink(InboxEvent.Refresh) } },
    )
    val scrollBehavior = rememberOrbitTopBarScroll()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(InboxEvent.MessageShown)
        }
    }
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 6
        }
    }
    LaunchedEffect(nearEnd, state.items.size) {
        if (nearEnd && state.items.isNotEmpty() && !state.endReached) state.eventSink(InboxEvent.LoadMore)
    }

    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        scrollBehavior = scrollBehavior,
        snackbar = snackbar,
        topBar = {
            OrbitTopBar(
                title = state.box.label(),
                subtitle = if (state.unreadCount > 0) stringResource(Res.string.inbox_unread_count, state.unreadCount) else stringResource(Res.string.inbox_all_caught_up),
                size = OrbitTopBarSize.Large,
                actions = {
                    OrbitIconButton(
                        onClick = { state.eventSink(InboxEvent.Refresh) },
                        content = { Icon(Icons.Filled.Refresh, stringResource(DsRes.string.action_refresh)) },
                    )
                    OrbitIconButton(
                        onClick = { state.eventSink(InboxEvent.MarkAllRead) },
                        enabled = state.unreadCount > 0 || state.items.any { it.isUnread },
                        content = { Icon(Icons.Filled.Done, stringResource(Res.string.inbox_mark_all_read)) },
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            BoxChips(selected = state.box, boxes = state.capabilities.inboxBoxes, onSelect = { state.eventSink(InboxEvent.SelectBox(it)) })
            val phase = when {
                state.isLoading -> BodyPhase.Loading
                state.error != null && state.items.isEmpty() -> BodyPhase.Error
                else -> BodyPhase.Content
            }
            OrbitCrossfade(phase, Modifier.weight(1f)) { shown ->
                when (shown) {
                    BodyPhase.Loading -> LoadingState()
                    BodyPhase.Error ->
                        ErrorState(state.error.orEmpty(), onRetry = { state.eventSink(InboxEvent.Refresh) })
                    BodyPhase.Content -> OrbitPullToRefresh(isRefreshing = state.isRefreshing, onRefresh = { state.eventSink(InboxEvent.Refresh) }) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().then(if (twoPane) Modifier else Modifier.widthIn(max = Dimens.contentMaxWidth)),
                        ) {
                            if (state.items.isEmpty()) {
                                item(content = { EmptyBox(state.box) })
                            }
                            itemsIndexed(state.items, key = { _, item -> item.ref.key }) { index, item ->
                                Column(animateListItem().keyboardCursor(keyboard.isAt(index))) {
                                    InboxRow(
                                        item = item,
                                        selected = twoPane && state.selectedId == item.ref.key,
                                        onEvent = state.eventSink,
                                        twoPane = twoPane,
                                        sent = state.box == InboxBox.Sent,
                                        capabilities = state.capabilities,
                                    )
                                    OrbitDivider(style = OrbitDividerStyle.ListRow)
                                }
                            }
                            if (state.isAppending) item(content = { OrbitLoadingRow() })
                        }
                    }
                }
            }
        }
    }
}

/** Apollo's "Boxes", as scrolling tabs. */
@Composable
fun BoxChips(selected: InboxBox, boxes: List<InboxBox>, onSelect: (InboxBox) -> Unit, modifier: Modifier = Modifier) {
    OrbitTabRow(tabs = boxes, selected = selected, label = { it.label() }, onSelect = onSelect, modifier = modifier)
}

/**
 * An inbox row with the Inbox swipes from Settings › Gestures (Apollo's default: drag right = upvote, long:
 * downvote, comments only; drag left = mark read/unread, long: reply). Votes and replies only where the source
 * has them.
 */
@Composable
fun InboxRow(
    item: InboxItem,
    selected: Boolean,
    twoPane: Boolean,
    sent: Boolean,
    modifier: Modifier = Modifier,
    capabilities: SourceCapabilities = SourceCapabilities.All,
    onEvent: (InboxEvent) -> Unit,
) {
    val canReply = if (item.isComment) capabilities.canComment else SourceFeature.PrivateMessages in capabilities
    SwipeActions(
        list = SwipeList.Inbox,
        modifier = modifier,
        actionFor = { command ->
            when (command) {
                // Only comment replies and mentions can be voted on.
                SwipeCommand.Upvote -> swipeActionOf(command, onTrigger = { onEvent(InboxEvent.Vote(item, item.vote.toggled(VoteDirection.Up))) }).takeIf { item.isComment && capabilities.canVote }
                SwipeCommand.Downvote -> swipeActionOf(command, onTrigger = { onEvent(InboxEvent.Vote(item, item.vote.toggled(VoteDirection.Down))) }).takeIf { item.isComment && capabilities.canDownvote }
                SwipeCommand.MarkRead -> swipeActionOf(command, on = !item.isUnread, onTrigger = { onEvent(InboxEvent.ToggleRead(item)) })
                SwipeCommand.Reply -> swipeActionOf(command, onTrigger = { onEvent(InboxEvent.StartReply(item)) }).takeIf { canReply }
                else -> null
            }
        },
    ) {
        Surface(
            color = when {
                selected -> MaterialTheme.colorScheme.secondaryContainer
                item.isUnread -> MaterialTheme.colorScheme.surfaceContainerHigh
                else -> MaterialTheme.colorScheme.surface
            },
            modifier = Modifier.fillMaxWidth().throttledClickable { onEvent(InboxEvent.Open(item, inline = twoPane)) },
            content = { SharedRow(openInPane = if (twoPane) selected else null, card = item.threadId?.let(::MessageThreadKey), content = { InboxRowContent(item, sent) }) },
        )
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun InboxRowContent(item: InboxItem, sent: Boolean) {
    val now = Clock.System.now().epochSeconds
    Row(Modifier.padding(Dimens.space16), horizontalArrangement = Arrangement.spacedBy(Dimens.space12)) {
        val dot = if (item.isUnread) Modifier.background(MaterialTheme.colorScheme.primary, CircleShape) else Modifier
        Box(Modifier.padding(top = 6.dp).size(8.dp).then(dot))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
            val headline = @Composable {
                Text(
                    text = item.headline(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (item.isUnread) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // A conversation's subject flies into the title of the thread in the detail pane.
            val thread = item.threadId
            if (thread != null) {
                SharedRowElement(MessageSubjectKey(thread), shape = null, content = headline)
            } else {
                headline()
            }
            val kind = kindLabel(item.kind)
            val recipient = item.recipient
            val who = if (sent && recipient != null) stringResource(Res.string.inbox_to_user, recipient) else "u/${item.author}"
            Text(
                text = buildString {
                    append(kind)
                    append(" · ")
                    append(who)
                    item.subreddit?.let { append(" · r/").append(it) }
                    append(" · ")
                    append(relativeAge(item.createdUtcSeconds, now))
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(item.body, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
            if (item.isComment) {
                Text(
                    pluralStringResource(Res.plurals.inbox_points, item.score, compactCount(item.score)),
                    style = MaterialTheme.typography.labelMedium,
                    color = item.vote.tint(MaterialTheme.colorScheme.onSurfaceVariant),
                )
            }
        }
    }
}

private fun InboxItem.headline(): String = when (kind) {
    InboxItem.Kind.Message -> subject
    else -> postTitle ?: subject
}

@Composable
private fun kindLabel(kind: InboxItem.Kind): String = stringResource(
    when (kind) {
        InboxItem.Kind.Message -> Res.string.inbox_kind_message
        InboxItem.Kind.CommentReply -> Res.string.inbox_kind_comment_reply
        InboxItem.Kind.PostReply -> Res.string.inbox_kind_post_reply
        InboxItem.Kind.Mention -> Res.string.inbox_kind_mention
    },
)

@Composable
private fun EmptyBox(box: InboxBox) {
    EmptyState(
        title = if (box == InboxBox.Unread) stringResource(Res.string.inbox_empty_unread) else stringResource(Res.string.inbox_empty_box, box.label()),
        message = if (box == InboxBox.Unread) stringResource(Res.string.inbox_empty_unread_message) else null,
    )
}

/** Reply composer for a message or comment reply, as a bottom sheet that rides above the keyboard. */
@Composable
fun ReplySheet(target: InboxItem, sending: Boolean, onSend: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable(target.ref.key) { mutableStateOf("") }
    OrbitBottomSheet(onDismiss = onDismiss) {
        Column(
            Modifier.fillMaxWidth().imePadding().padding(horizontal = Dimens.space16).padding(bottom = Dimens.space16),
            verticalArrangement = Arrangement.spacedBy(Dimens.space12),
        ) {
            Text(stringResource(Res.string.inbox_reply_to, target.author), style = MaterialTheme.typography.titleMedium)
            Text(
                target.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            OrbitTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = stringResource(Res.string.inbox_reply_placeholder),
                minLines = 4,
                enabled = !sending,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                OrbitTextButton(onClick = onDismiss, enabled = !sending, content = { Text(stringResource(DsRes.string.action_cancel)) })
                OrbitButton(
                    onClick = { onSend(text) },
                    enabled = text.isNotBlank(),
                    loading = sending,
                    content = { Text(stringResource(DsRes.string.action_send)) },
                )
            }
        }
    }
}

/** Apollo's signed-out Inbox splash. */
@Composable
fun SignedOutInbox(onSignIn: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(Dimens.space24),
        verticalArrangement = Arrangement.spacedBy(Dimens.space16, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Email, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(Res.string.inbox_signed_out_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(Res.string.inbox_signed_out_message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OrbitButton(onClick = onSignIn, content = { Text(stringResource(Res.string.inbox_sign_in)) })
    }
}
