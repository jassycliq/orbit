package com.jassycliq.orbit.core.media

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.SheetAction
import com.jassycliq.orbit.core.designsystem.components.rememberCopyText
import com.jassycliq.orbit.core.designsystem.components.rememberShareText
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_copy_link
import com.jassycliq.orbit.core.designsystem.resources.action_share_link
import com.jassycliq.orbit.core.media.resources.Res
import com.jassycliq.orbit.core.media.resources.media_download_video
import com.jassycliq.orbit.core.media.resources.media_save_gif
import com.jassycliq.orbit.core.media.resources.media_save_image
import com.jassycliq.orbit.core.media.resources.media_save_images
import com.jassycliq.orbit.core.media.resources.media_share_album_link
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.SaveKind
import com.jassycliq.orbit.core.model.saveKind
import com.jassycliq.orbit.core.model.savesSeveral
import org.jetbrains.compose.resources.stringResource

/** Apollo's save labels: Save Image (Save All Images for an album), Save GIF, Download Video. */
@Composable
fun mediaSaveLabel(kind: SaveKind, several: Boolean = false): String = stringResource(
    when (kind) {
        SaveKind.Image -> if (several) Res.string.media_save_images else Res.string.media_save_image
        SaveKind.Gif -> Res.string.media_save_gif
        SaveKind.Video -> Res.string.media_download_video
    },
)

/**
 * The media rows of a post's ••• menu (Apollo's share submenu): Save Image / Save All Images / Save GIF /
 * Download Video, and Share Album Link for galleries and albums ([albumLink], the link to hand out).
 * Empty for text and link posts.
 */
@Composable
fun postMediaActions(media: Media, albumLink: String?, onSave: () -> Unit): List<SheetAction> {
    val kind = media.saveKind() ?: return emptyList()
    val share = rememberShareText()
    return buildList {
        add(SheetAction(mediaSaveLabel(kind, media.savesSeveral()), Icons.Filled.Done, onClick = onSave))
        if (albumLink != null && media.savesSeveral()) {
            add(SheetAction(stringResource(Res.string.media_share_album_link), Icons.Filled.Share) { share(albumLink) })
        }
    }
}

/**
 * Apollo's hold menu on feed and header videos/GIFs: Copy Link, Save GIF / Download Video and Share Link.
 * [onCopied] confirms a copy (or a desktop share, which copies).
 */
@Composable
fun MediaHoldSheet(link: String, kind: SaveKind, onSave: () -> Unit, onCopied: () -> Unit, onDismiss: () -> Unit, title: String? = null) {
    val share = rememberShareText()
    val copy = rememberCopyText()
    val shareUrl = shareableMediaUrl(link)
    ActionSheet(
        title = title,
        onDismiss = onDismiss,
        actions = listOf(
            SheetAction(stringResource(DsRes.string.action_copy_link), Icons.Filled.Edit) {
                copy(shareUrl)
                onCopied()
            },
            SheetAction(mediaSaveLabel(kind), Icons.Filled.Done, onClick = onSave),
            SheetAction(stringResource(DsRes.string.action_share_link), Icons.Filled.Share) { if (share(shareUrl)) onCopied() },
        ),
    )
}
