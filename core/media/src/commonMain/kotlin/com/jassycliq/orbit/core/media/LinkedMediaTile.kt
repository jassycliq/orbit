package com.jassycliq.orbit.core.media

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.PeekableMedia
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.orbitSharedElement
import com.jassycliq.orbit.core.designsystem.components.rememberThrottleFirst
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.media.resources.Res
import com.jassycliq.orbit.core.media.resources.media_linked
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MdBlock
import com.jassycliq.orbit.core.model.mediaLink
import com.jassycliq.orbit.core.model.peekImageUrl
import com.jassycliq.orbit.core.model.playsInline
import com.jassycliq.orbit.core.model.posterlessStill
import com.jassycliq.orbit.core.model.previewImageUrl
import com.jassycliq.orbit.core.model.saveKind
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/** How a page shows the media its text links to: the feed's rules for blurring and autoplay, and whose [turns] it is. */
class LinkedMediaStyle(val blurred: Boolean, val autoplay: Boolean, val showProgress: Boolean, val turns: InlineTurns)

/**
 * Media that a comment or a post's text links to, shown there. Its size isn't known until it loads, so it always takes
 * the same room (a list never jumps as pictures arrive) and shows whole inside it, at its own proportions. A tap opens
 * it, flying out of here ([sharedKey]). As in a post, holding an image peeks at it and holding a video opens its menu.
 */
@Composable
fun LinkedMediaTile(
    link: MdBlock.LinkedMedia,
    sharedKey: Any,
    style: LinkedMediaStyle,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val media = link.media
    val blurred = style.blurred
    val autoplay = style.autoplay && !blurred
    val turn = sharedKey.toString()
    val playing = autoplay && media.playsInline() && style.turns.isTurnOf(turn)
    // As in the feed, a video that has played stays, paused on its frame, until it scrolls away.
    var hasPlayed by remember(media) { mutableStateOf(false) }
    SideEffect { if (playing) hasPlayed = true }
    if (autoplay) PreloadVideo(media)

    // Saved, so a comment that scrolls back in has its picture's shape from the first frame.
    var ratio by rememberSaveable(link.url) { mutableFloatStateOf(0f) }
    var failed by remember(link.url) { mutableStateOf(false) }
    var muted by remember { mutableStateOf(true) }
    var holdMenu by remember { mutableStateOf(false) }
    val holdLink = media.mediaLink().takeIf { media !is Media.Image || media.animated }
    val holdKind = media.saveKind()
    if (holdMenu && holdLink != null && holdKind != null) {
        MediaHoldSheet(link = holdLink, kind = holdKind, onSave = onSave, onCopied = onCopied, onDismiss = { holdMenu = false })
    }
    val description = link.label.takeUnless { it.isBlank() || it == link.url } ?: stringResource(Res.string.media_linked)
    val shape = MaterialTheme.shapes.large
    Box(modifier.fillMaxWidth().room(), contentAlignment = Alignment.TopStart) {
        PeekableMedia(
            peekUrl = media.peekImageUrl().takeIf { !blurred && holdLink == null },
            onOpen = rememberThrottleFirst(onOpen),
            onHold = if (holdLink != null && !blurred) { { holdMenu = true } } else null,
            modifier = (if (ratio > 0f) Modifier.aspectRatio(ratio) else Modifier.fillMaxSize())
                .takesInlineTurns(style.turns, turn, enabled = autoplay && media.playsInline())
                .warmVideoOnPress(media.takeIf { !blurred }),
        ) {
            Box(Modifier.fillMaxSize().clip(shape)) {
                // The poster is what flies; a playing video covers it at rest (see videoInFlight).
                Box(Modifier.fillMaxSize().orbitSharedElement(sharedKey, shape)) {
                    RemoteImage(
                        url = media.previewImageUrl(),
                        still = media.posterlessStill(),
                        contentDescription = description,
                        contentScale = ContentScale.Crop,
                        blurred = blurred,
                        modifier = Modifier.fillMaxSize().videoInFlight(media.takeIf { !blurred }),
                        onLoaded = { size -> size.ratio()?.let { ratio = it } },
                        onFailed = { failed = true },
                    )
                    if (playing && media is Media.Image) {
                        RemoteImage(media.url, description, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, animate = true)
                    }
                }
                // Nothing to see: the link says what was here.
                if (failed && media is Media.Image) {
                    Text(
                        link.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.Center).padding(Dimens.space16),
                    )
                }
                if (media is Media.Video && (playing || (hasPlayed && autoplay))) {
                    InlineVideo(
                        source = media.toVideoSource(),
                        muted = muted,
                        onToggleMute = { muted = !muted },
                        showProgress = style.showProgress,
                        active = playing,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                MediaBadge(media, playing, Modifier.align(Alignment.BottomEnd).padding(Dimens.space8))
            }
        }
    }
}

/** As tall as the media may get at this width, whatever it turns out to be. */
private fun Modifier.room(): Modifier = layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = minOf(MAX_HEIGHT.roundToPx(), (width / ROOM).roundToInt())
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(width, height) { placeable.place(0, 0) }
}

private fun Size.ratio(): Float? =
    if (isSpecified && width > 0f && height > 0f) (width / height).coerceIn(NARROWEST, WIDEST) else null

private val MAX_HEIGHT = 280.dp

/** The room it takes in a narrow (deeply nested) comment, where [MAX_HEIGHT] would leave most of it empty. */
private const val ROOM = 4f / 3f

/** Past these a picture is cropped: a long strip would be too thin to see or tap. */
private const val NARROWEST = 0.4f
private const val WIDEST = 3f
