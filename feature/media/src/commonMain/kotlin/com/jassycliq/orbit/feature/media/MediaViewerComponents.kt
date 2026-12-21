package com.jassycliq.orbit.feature.media

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.feature.media.screen.MediaItem

/**
 * One page: a zoomable image, or a video poster. Pinch zooms; while zoomed, one-finger drags pan the image
 * (and the pager + dismiss gesture are disabled by the host). Double-tap toggles 1x / 2.5x.
 */
@Composable
fun MediaPage(item: MediaItem, onZoomChanged: (Boolean) -> Unit, onTap: () -> Unit, modifier: Modifier = Modifier) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    fun setScale(value: Float) {
        scale = value.coerceIn(1f, 5f)
        if (scale == 1f) offset = Offset.Zero
        onZoomChanged(scale > 1f)
    }
    val uriHandler = LocalUriHandler.current

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(item.url) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { setScale(if (scale > 1f) 1f else 2.5f) },
                )
            }
            .pointerInput(item.url) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointers = event.changes.count { it.pressed }
                        if (pointers >= 2 || scale > 1f) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            setScale(scale * zoom)
                            if (scale > 1f) offset += pan
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val imageModifier = Modifier.fillMaxSize().graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationX = offset.x
            translationY = offset.y
        }
        if (item.isVideo) {
            RemoteImage(item.posterUrl, null, imageModifier, contentScale = ContentScale.Fit)
            // Inline playback is a follow-up (needs a platform player); hand the stream to the system for now.
            FilledTonalButton(onClick = { uriHandler.openUri(item.url) }) {
                Icon(Icons.Filled.PlayArrow, null)
                Text("Play video")
            }
        } else {
            RemoteImage(item.url, item.caption, imageModifier, contentScale = ContentScale.Fit)
        }
    }
}

@Composable
fun BoxScope.ViewerChrome(
    current: Int,
    count: Int,
    item: MediaItem?,
    hasComments: Boolean,
    onClose: () -> Unit,
    onComments: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(Dimens.space8),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
        if (count > 1) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = Color.Black.copy(alpha = 0.6f)) {
                Text("${current + 1} / $count", Modifier.padding(horizontal = Dimens.space12, vertical = Dimens.space4), color = Color.White)
            }
        }
        Box {
            FilledTonalIconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "More") }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                item?.let {
                    DropdownMenuItem(text = { Text("Open in browser") }, onClick = { menuOpen = false; uriHandler.openUri(it.url) })
                }
            }
        }
    }
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(Dimens.space16),
        verticalArrangement = Arrangement.spacedBy(Dimens.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item?.caption?.let {
            Surface(shape = MaterialTheme.shapes.large, color = Color.Black.copy(alpha = 0.6f)) {
                Text(it, Modifier.padding(Dimens.space12), color = Color.White)
            }
        }
        if (hasComments) FilledTonalButton(onClick = onComments) { Text("Comments") }
    }
}
