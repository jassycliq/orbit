package com.jassycliq.orbit.core.media

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import com.jassycliq.orbit.core.model.Media
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Gets [media]'s video ready while the finger is still on its thumbnail: a tap lasts around a tenth of a second,
 * and the viewer's flight a few more, which is time to look the video up, open the stream and start the decoder.
 * It only watches the touch (nothing is consumed), waits [PRESS_SETTLE_MS] so the start of a scroll builds
 * nothing, and lets go as soon as the press turns into a drag. After a tap it holds the player for
 * [HAND_OVER_MS], by when the viewer has borrowed it. Pressing is asking for the video, so this doesn't depend on
 * the autoplay setting. Null [media] (blurred, so a tap only reveals it) does nothing.
 */
@Composable
fun Modifier.warmVideoOnPress(media: Media?): Modifier {
    if (media !is Media.Video && media !is Media.Hosted) return this
    val players = LocalSharedVideoPlayers.current
    return pointerInput(media, players) {
        coroutineScope {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val tapped = CompletableDeferred<Unit>()
                val warming = launch {
                    delay(PRESS_SETTLE_MS)
                    val hold = players.sourceOf(media)?.let(players::warm) ?: return@launch
                    try {
                        tapped.await()
                        delay(HAND_OVER_MS)
                    } finally {
                        hold.cancel()
                    }
                }
                if (staysPut(down.id)) tapped.complete(Unit) else warming.cancel()
            }
        }
    }
}

/** Waits for the finger to lift; false once it has moved past the touch slop (a scroll or a swipe). */
private suspend fun AwaitPointerEventScope.staysPut(pointer: PointerId): Boolean {
    var movedX = 0f
    var movedY = 0f
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == pointer } ?: return false
        if (!change.pressed) return true
        movedX += change.position.x - change.previousPosition.x
        movedY += change.position.y - change.previousPosition.y
        if (movedX * movedX + movedY * movedY > viewConfiguration.touchSlop * viewConfiguration.touchSlop) return false
    }
}

/** A scroll has usually passed the touch slop by now; a tap is usually still down. */
private const val PRESS_SETTLE_MS = 40L

/** Long enough for the viewer to open and borrow the player, short enough not to keep an unused one around. */
private const val HAND_OVER_MS = 2_000L
