package com.jassycliq.orbit.feature.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import kotlinx.coroutines.delay

/** Whether someone is busy with the viewer: a finger is down, or a finger or key was just used. */
internal class ViewerActivity {
    var touching by mutableStateOf(false)
        private set
    var presses by mutableIntStateOf(0)
        private set

    /** Watches every touch and key on its way to whatever handles it, and takes none of them. */
    val watch: Modifier = Modifier
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val down = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }
                    if (down && !touching) presses++
                    touching = down
                }
            }
        }
        .onPreviewKeyEvent {
            presses++
            false
        }
}

/**
 * Calls [onTimeout] once the controls have been left alone for [CONTROLS_TIMEOUT_MS] while [running]. A finger on the
 * screen holds the wait and lifting it starts a new one, as does a key. The system's own "time to take action" setting
 * lengthens it, and with a screen reader on the controls stay, since hiding them would take them from under its focus.
 */
@Composable
internal fun ControlsTimeout(running: Boolean, activity: ViewerActivity, onTimeout: () -> Unit) {
    val accessibility = LocalAccessibilityManager.current
    val timeout by rememberUpdatedState(onTimeout)
    LaunchedEffect(running, activity.touching, activity.presses) {
        if (!running || activity.touching) return@LaunchedEffect
        delay(
            accessibility?.calculateRecommendedTimeoutMillis(CONTROLS_TIMEOUT_MS, containsIcons = true, containsText = true, containsControls = true)
                ?: CONTROLS_TIMEOUT_MS,
        )
        timeout()
    }
}

/** Long enough to find a button and reach it, short enough not to sit on the video. */
internal const val CONTROLS_TIMEOUT_MS = 3_000L
