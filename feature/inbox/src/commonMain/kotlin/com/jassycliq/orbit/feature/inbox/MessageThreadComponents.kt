package com.jassycliq.orbit.feature.inbox

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.SheetAction
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_send
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.relativeAge
import com.jassycliq.orbit.feature.inbox.resources.Res
import com.jassycliq.orbit.feature.inbox.resources.inbox_message
import com.jassycliq.orbit.feature.inbox.resources.inbox_message_author_prefix
import com.jassycliq.orbit.feature.inbox.resources.message_done_selecting
import com.jassycliq.orbit.feature.inbox.resources.message_mark_unread
import com.jassycliq.orbit.feature.inbox.resources.message_select_text
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.jetbrains.compose.resources.stringResource

/**
 * One chat bubble: yours on the right, theirs on the left. Long-press for actions (Select Text, and
 * Mark Unread on their messages).
 */
@OptIn(ExperimentalTime::class, ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(message: InboxItem, mine: Boolean, onMarkUnread: () -> Unit, modifier: Modifier = Modifier) {
    var menuOpen by remember { mutableStateOf(false) }
    var selecting by remember { mutableStateOf(false) }
    val now = Clock.System.now().epochSeconds
    Box(modifier, contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .combinedClickable(onClick = { selecting = false }, onLongClick = { menuOpen = true }),
            ) {
                val body = @Composable {
                    Text(
                        message.body,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = Dimens.space16, vertical = Dimens.space12),
                    )
                }
                if (selecting) SelectionContainer(content = { body() }) else body()
                if (menuOpen) {
                    ActionSheet(
                        onDismiss = { menuOpen = false },
                        actions = buildList {
                            add(SheetAction(if (selecting) stringResource(Res.string.message_done_selecting) else stringResource(Res.string.message_select_text), Icons.Filled.Edit) { selecting = !selecting })
                            if (!mine) add(SheetAction(stringResource(Res.string.message_mark_unread), Icons.Filled.Email, onClick = onMarkUnread))
                        },
                    )
                }
            }
            Text(
                text = relativeAge(message.createdUtcSeconds, now).let { age ->
                    if (mine) age else stringResource(Res.string.inbox_message_author_prefix, message.author, age)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Dimens.space8, vertical = Dimens.space2),
            )
        }
    }
}

/** Reply bar docked above the keyboard, like Apollo's message composer. */
@Composable
fun MessageReplyBar(sending: Boolean, onSend: (text: String, onSent: () -> Unit) -> Unit, modifier: Modifier = Modifier) {
    var text by rememberSaveable { mutableStateOf("") }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = Dimens.space12, vertical = Dimens.space8),
            horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(Res.string.inbox_message)) },
                maxLines = 5,
                enabled = !sending,
                modifier = Modifier.weight(1f),
            )
            if (sending) {
                LoadingIndicator(Modifier.size(48.dp))
            } else {
                IconButton(
                    onClick = { onSend(text) { text = "" } },
                    enabled = text.isNotBlank(),
                    content = { Icon(Icons.AutoMirrored.Filled.Send, stringResource(DsRes.string.action_send)) },
                )
            }
        }
    }
}
