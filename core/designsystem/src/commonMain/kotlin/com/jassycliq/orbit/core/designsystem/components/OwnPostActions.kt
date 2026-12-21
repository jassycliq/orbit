package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_cancel
import com.jassycliq.orbit.core.designsystem.resources.action_delete
import com.jassycliq.orbit.core.designsystem.resources.action_edit
import com.jassycliq.orbit.core.designsystem.resources.action_mark_nsfw
import com.jassycliq.orbit.core.designsystem.resources.action_mark_spoiler
import com.jassycliq.orbit.core.designsystem.resources.action_set_flair
import com.jassycliq.orbit.core.designsystem.resources.action_unmark_nsfw
import com.jassycliq.orbit.core.designsystem.resources.action_unmark_spoiler
import com.jassycliq.orbit.core.designsystem.resources.delete_post_text
import com.jassycliq.orbit.core.designsystem.resources.delete_post_title
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SourceCapabilities
import org.jetbrains.compose.resources.stringResource

/** What the own-post rows of a ••• sheet send back. */
sealed interface OwnPostAction {
    /** Edit the text (text posts only). */
    data object Edit : OwnPostAction

    /** Delete, after the [DeletePostDialog]. */
    data object RequestDelete : OwnPostAction
    data class SetNsfw(val nsfw: Boolean) : OwnPostAction
    data class SetSpoiler(val spoiler: Boolean) : OwnPostAction

    /** Open the community's flair picker for this post. */
    data object SetFlair : OwnPostAction
}

/**
 * Apollo's rows for your own post, in its order: Edit (text posts), Set Flair, Mark/Unmark NSFW, Mark/Unmark Spoiler,
 * then Delete. Empty when [isMine] is false or the source can't edit posts; each row needs its own feature.
 */
@Composable
fun ownPostActions(post: Post, isMine: Boolean, capabilities: SourceCapabilities, onAction: (OwnPostAction) -> Unit): List<SheetAction> {
    if (!isMine || !capabilities.canEditOwn) return emptyList()
    return buildList {
        if (post.isSelf) add(SheetAction(stringResource(Res.string.action_edit), Icons.Filled.Edit) { onAction(OwnPostAction.Edit) })
        if (capabilities.canSetPostFlair) add(SheetAction(stringResource(Res.string.action_set_flair), Icons.Filled.Create) { onAction(OwnPostAction.SetFlair) })
        if (capabilities.canMarkNsfw) {
            add(
                SheetAction(stringResource(if (post.isNsfw) Res.string.action_unmark_nsfw else Res.string.action_mark_nsfw), Icons.Filled.Warning) {
                    onAction(OwnPostAction.SetNsfw(!post.isNsfw))
                },
            )
        }
        if (capabilities.canMarkSpoiler) {
            add(
                SheetAction(stringResource(if (post.isSpoiler) Res.string.action_unmark_spoiler else Res.string.action_mark_spoiler), Icons.Filled.Info) {
                    onAction(OwnPostAction.SetSpoiler(!post.isSpoiler))
                },
            )
        }
        add(SheetAction(stringResource(Res.string.action_delete), Icons.Filled.Delete, destructive = true) { onAction(OwnPostAction.RequestDelete) })
    }
}

/** "Delete this post?" with a destructive Delete. */
@Composable
fun DeletePostDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    OrbitAlertDialog(
        title = stringResource(Res.string.delete_post_title),
        message = stringResource(Res.string.delete_post_text),
        confirmLabel = stringResource(Res.string.action_delete),
        onConfirm = onConfirm,
        dismissLabel = stringResource(Res.string.action_cancel),
        onDismiss = onDismiss,
        destructive = true,
    )
}
