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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.throttledClickable
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.nsfw
import com.jassycliq.orbit.core.designsystem.resources.spoiler
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.data.settings.ThumbnailSize
import com.jassycliq.orbit.feature.feed.resources.Res
import com.jassycliq.orbit.feature.feed.resources.feed_gallery_image
import com.jassycliq.orbit.feature.feed.resources.feed_gallery_more
import com.jassycliq.orbit.feature.feed.resources.feed_tap_to_reveal
import com.jassycliq.orbit.feature.feed.resources.feed_text_post
import org.jetbrains.compose.resources.stringResource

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
 * left. More than three puts a "+N" on the last tile. [picture] makes the shared element a tile's image flies into the
 * viewer as, with the tile's shape; a tap on any tile opens the viewer at that image.
 */
@Composable
internal fun GalleryMosaic(
    gallery: Media.Gallery,
    blurred: Boolean,
    onOpen: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    picture: @Composable (index: Int, shape: Shape, content: @Composable () -> Unit) -> Unit,
) {
    val count = gallery.images.size
    val gap = Dimens.space4
    @Composable
    fun Tile(index: Int, tileModifier: Modifier) {
        val label = stringResource(Res.string.feed_gallery_image, index + 1, count)
        Box(tileModifier.clip(MaterialTheme.shapes.small).throttledClickable(role = Role.Image) { onOpen(index) }) {
            val image = gallery.images[index]
            val more = count - MOSAIC_TILES
            picture(index, mosaicTileShape(index, count)) {
                RemoteImage(url = image.previewUrl ?: image.url, contentDescription = label, blurred = blurred, modifier = Modifier.fillMaxSize())
                // Part of what flies, so it fades in as a picture lands under it.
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

/**
 * How a tile looks at rest, for its flight to the viewer: the mosaic's own corners on its outer side, a tile's on the
 * sides facing the others.
 */
@Composable
private fun mosaicTileShape(index: Int, count: Int): Shape {
    val outer = MaterialTheme.shapes.large
    val inner = MaterialTheme.shapes.small
    if (index == 0) return RoundedCornerShape(topStart = outer.topStart, topEnd = inner.topEnd, bottomEnd = inner.bottomEnd, bottomStart = outer.bottomStart)
    return RoundedCornerShape(
        topStart = inner.topStart,
        topEnd = if (index == 1) outer.topEnd else inner.topEnd,
        bottomEnd = if (index == 2 || count == 2) outer.bottomEnd else inner.bottomEnd,
        bottomStart = inner.bottomStart,
    )
}

private const val MOSAIC_TILES = 3
private const val MOSAIC_ASPECT = 4f / 3f
