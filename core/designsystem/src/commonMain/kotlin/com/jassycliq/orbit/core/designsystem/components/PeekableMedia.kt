package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.preview
import org.jetbrains.compose.resources.stringResource

/**
 * Tap opens the media viewer, with this thumbnail's bounds in the window so the viewer can zoom out of
 * it; press-and-hold shows a full-size peek that disappears on release (Apollo's long-press media preview).
 */
@Composable
fun PeekableMedia(
    peekUrl: String?,
    onOpen: (bounds: Rect) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var peeking by remember { mutableStateOf(false) }
    // Only read when tapped, so layout passes don't recompose this.
    var bounds by remember { mutableStateOf(Rect.Zero) }
    Box(
        modifier.onGloballyPositioned { bounds = it.boundsInWindow() }.pointerInput(peekUrl) {
            detectTapGestures(
                onTap = { onOpen(bounds) },
                onLongPress = { if (peekUrl != null) peeking = true },
                onPress = {
                    tryAwaitRelease()
                    peeking = false
                },
            )
        },
    ) {
        content()
        if (peeking && peekUrl != null) {
            Popup(alignment = Alignment.Center, properties = PopupProperties(focusable = false)) {
                RemoteImage(
                    url = peekUrl,
                    contentDescription = stringResource(Res.string.preview),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(28.dp)),
                )
            }
        }
    }
}
