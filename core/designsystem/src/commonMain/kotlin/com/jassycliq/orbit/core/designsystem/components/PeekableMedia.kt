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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.preview
import org.jetbrains.compose.resources.stringResource

/**
 * Tap opens the media viewer (the thumbnail flies into it as a shared element, see [orbitSharedElement]);
 * press-and-hold shows a full-size peek that disappears on release (Apollo's long-press media preview).
 * Without a [peekUrl], holding calls [onHold] instead (Apollo's Copy Link / Save / Share menu on videos).
 */
@Composable
fun PeekableMedia(
    peekUrl: String?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onHold: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var peeking by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    // Not keys of the gesture: they're new whenever the row redraws, which would drop a tap under way.
    val currentPeekUrl by rememberUpdatedState(peekUrl)
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnHold by rememberUpdatedState(onHold)
    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures(
                onTap = { currentOnOpen() },
                onLongPress = {
                    when {
                        currentPeekUrl != null -> peeking = true
                        else -> currentOnHold?.let { hold ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            hold()
                        }
                    }
                },
                onPress = {
                    tryAwaitRelease()
                    peeking = false
                },
            )
        }.semantics(mergeDescendants = true) {
            role = Role.Button
            onClick {
                currentOnOpen()
                true
            }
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
