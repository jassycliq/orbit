package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_collapse_thread
import com.jassycliq.orbit.core.designsystem.resources.action_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_hide
import com.jassycliq.orbit.core.designsystem.resources.action_mark_read
import com.jassycliq.orbit.core.designsystem.resources.action_mark_unread
import com.jassycliq.orbit.core.designsystem.resources.action_reply
import com.jassycliq.orbit.core.designsystem.resources.action_save
import com.jassycliq.orbit.core.designsystem.resources.action_unhide
import com.jassycliq.orbit.core.designsystem.resources.action_unsave
import com.jassycliq.orbit.core.designsystem.resources.action_upvote
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.model.SwipeLayouts
import com.jassycliq.orbit.core.model.SwipeList
import org.jetbrains.compose.resources.stringResource

/** The user's swipe slots per list (Settings › Gestures), provided at the app root. */
val LocalSwipeLayouts = staticCompositionLocalOf { SwipeLayouts.Default }

/**
 * A [command]'s swipe: its icon, label and fill. [on] flips toggles to their undo label (Unsave, Unhide, Mark
 * unread). Null for [SwipeCommand.None].
 */
@Composable
fun swipeActionOf(command: SwipeCommand, on: Boolean = false, onTrigger: () -> Unit): SwipeAction? = when (command) {
    SwipeCommand.None -> null
    SwipeCommand.Upvote -> SwipeAction(Icons.Filled.KeyboardArrowUp, stringResource(Res.string.action_upvote), OrbitColors.Upvote, onTrigger)
    SwipeCommand.Downvote -> SwipeAction(Icons.Filled.KeyboardArrowDown, stringResource(Res.string.action_downvote), OrbitColors.Downvote, onTrigger)
    SwipeCommand.Save -> SwipeAction(Icons.Filled.Star, stringResource(if (on) Res.string.action_unsave else Res.string.action_save), OrbitColors.Save, onTrigger)
    SwipeCommand.Reply -> SwipeAction(Icons.Filled.Edit, stringResource(Res.string.action_reply), OrbitColors.Reply, onTrigger)
    SwipeCommand.Hide -> SwipeAction(Icons.Filled.Close, stringResource(if (on) Res.string.action_unhide else Res.string.action_hide), MaterialTheme.colorScheme.secondary, onTrigger)
    SwipeCommand.Collapse -> SwipeAction(Icons.Filled.KeyboardArrowUp, stringResource(Res.string.action_collapse_thread), OrbitColors.Collapse, onTrigger)
    SwipeCommand.MarkRead -> SwipeAction(Icons.Filled.Done, stringResource(if (on) Res.string.action_mark_unread else Res.string.action_mark_read), OrbitColors.Save, onTrigger)
}

/**
 * [SwipeActions] laid out the way the user set up [list] ([LocalSwipeLayouts]). [actionFor] turns each slot's
 * command into this row's swipe (usually [swipeActionOf]), or null where the row can't do it, which leaves the
 * slot empty.
 */
@Composable
fun SwipeActions(
    list: SwipeList,
    actionFor: @Composable (SwipeCommand) -> SwipeAction?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val slots = LocalSwipeLayouts.current[list]
    SwipeActions(
        modifier = modifier,
        leadingShort = actionFor(slots.leadingShort),
        leadingLong = actionFor(slots.leadingLong),
        trailingShort = actionFor(slots.trailingShort),
        trailingLong = actionFor(slots.trailingLong),
        enabled = enabled,
        content = content,
    )
}
