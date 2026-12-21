package com.jassycliq.orbit.feature.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.jassycliq.orbit.core.designsystem.components.OrbitAlertDialog
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.throttledClickable
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_ok
import com.jassycliq.orbit.core.designsystem.resources.nsfw
import com.jassycliq.orbit.core.designsystem.resources.spoiler
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.core.model.relativeAge
import com.jassycliq.orbit.data.settings.ThumbnailSize
import com.jassycliq.orbit.feature.feed.resources.Res
import com.jassycliq.orbit.feature.feed.resources.feed_details_edited
import com.jassycliq.orbit.feature.feed.resources.feed_details_posted
import com.jassycliq.orbit.feature.feed.resources.feed_details_ratio
import com.jassycliq.orbit.feature.feed.resources.feed_details_score
import com.jassycliq.orbit.feature.feed.resources.feed_edited
import com.jassycliq.orbit.feature.feed.resources.feed_gallery_image
import com.jassycliq.orbit.feature.feed.resources.feed_gallery_more
import com.jassycliq.orbit.feature.feed.resources.feed_post_details
import com.jassycliq.orbit.feature.feed.resources.feed_post_details_hint
import com.jassycliq.orbit.feature.feed.resources.feed_tap_to_reveal
import com.jassycliq.orbit.feature.feed.resources.feed_text_post
import com.jassycliq.orbit.feature.feed.resources.feed_upvote_ratio
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** A post's upvote ratio as a whole percentage, or null when the source doesn't report one. */
internal fun Post.upvotePercent(): Int? = upvoteRatio?.let { (it * 100).roundToInt().coerceIn(0, 100) }

/**
 * The info row's "% upvoted" and edited pencil (Apollo's stats row). Either one opens the post's details:
 * when it was posted and edited, its score and the ratio. Nothing shows when the source reports neither.
 */
@Composable
internal fun PostStats(post: Post, nowSeconds: Long) {
    val percent = post.upvotePercent()
    val edited = post.editedUtcSeconds
    if (percent == null && edited == null) return
    var details by remember { mutableStateOf(false) }
    val hint = stringResource(Res.string.feed_post_details_hint)
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .throttledClickable(role = Role.Button) { details = true }
            .semantics { contentDescription = hint }
            .padding(vertical = Dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space4),
    ) {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Text("·", style = MaterialTheme.typography.labelMedium, color = color)
        if (edited != null) {
            Icon(Icons.Filled.Edit, stringResource(Res.string.feed_edited), Modifier.size(Dimens.iconInline), tint = color)
        }
        if (percent != null) {
            Text(stringResource(Res.string.feed_upvote_ratio, percent), style = MaterialTheme.typography.labelMedium, color = color)
        }
    }
    if (details) PostDetailsDialog(post, nowSeconds, onDismiss = { details = false })
}

@Composable
private fun PostDetailsDialog(post: Post, nowSeconds: Long, onDismiss: () -> Unit) {
    val lines = buildList {
        add(stringResource(Res.string.feed_details_posted, relativeAge(post.createdUtcSeconds, nowSeconds)))
        post.editedUtcSeconds?.let { add(stringResource(Res.string.feed_details_edited, relativeAge(it, nowSeconds))) }
        add(stringResource(Res.string.feed_details_score, compactCount(post.score)))
        post.upvotePercent()?.let { add(stringResource(Res.string.feed_details_ratio, it)) }
    }
    OrbitAlertDialog(
        title = stringResource(Res.string.feed_post_details),
        confirmLabel = stringResource(DsRes.string.action_ok),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.space8),
                content = { lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) } },
            )
        },
    )
}

/** The side of a compact row's thumbnail for Apollo's Thumbnail Size. */
internal fun compactThumbnailSize(size: ThumbnailSize) = when (size) {
    ThumbnailSize.Small -> Dimens.compactThumbnail
    ThumbnailSize.Large -> Dimens.compactThumbnailLarge
}

/** The text-post stand-in for a compact thumbnail. */
@Composable
internal fun SelfPostThumbnail(modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.AutoMirrored.Filled.List,
                stringResource(Res.string.feed_text_post),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** On blurred media: what it's hidden for (NSFW or spoiler) and that a tap shows it in place. */
@Composable
internal fun RevealPill(post: Post, modifier: Modifier = Modifier) {
    val reason = stringResource(if (post.isNsfw) DsRes.string.nsfw else DsRes.string.spoiler)
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        modifier = modifier,
    ) {
        Text(
            stringResource(Res.string.feed_tap_to_reveal, reason),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = Dimens.space12, vertical = Dimens.space8),
        )
    }
}

/**
 * Apollo's gallery mosaic in Large cards: two images side by side, or three with the first one tall on the
 * left. More than three puts a "+N" on the last tile. [first] draws tile 0 (the shared element that flies
 * into the viewer); a tap on any tile opens the viewer at that image.
 */
@Composable
internal fun GalleryMosaic(
    gallery: Media.Gallery,
    blurred: Boolean,
    onOpen: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    first: @Composable (Modifier) -> Unit,
) {
    val count = gallery.images.size
    val gap = Dimens.space4
    @Composable
    fun Tile(index: Int, tileModifier: Modifier) {
        val label = stringResource(Res.string.feed_gallery_image, index + 1, count)
        Box(tileModifier.clip(MaterialTheme.shapes.small).throttledClickable(role = Role.Image) { onOpen(index) }) {
            if (index == 0) {
                first(Modifier.fillMaxSize())
            } else {
                val image = gallery.images[index]
                RemoteImage(url = image.previewUrl ?: image.url, contentDescription = label, blurred = blurred, modifier = Modifier.fillMaxSize())
            }
            val more = count - MOSAIC_TILES
            if (index == MOSAIC_TILES - 1 && more > 0) {
                Surface(color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f), modifier = Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(Res.string.feed_gallery_more, more),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                        )
                    }
                }
            }
        }
    }
    Row(modifier.fillMaxWidth().aspectRatio(MOSAIC_ASPECT), horizontalArrangement = Arrangement.spacedBy(gap)) {
        Tile(0, Modifier.weight(1f).fillMaxHeight())
        if (count == 2) {
            Tile(1, Modifier.weight(1f).fillMaxHeight())
        } else {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                Tile(1, Modifier.weight(1f).fillMaxWidth())
                Tile(2, Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

private const val MOSAIC_TILES = 3
private const val MOSAIC_ASPECT = 4f / 3f
