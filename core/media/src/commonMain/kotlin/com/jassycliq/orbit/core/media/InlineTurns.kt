package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.math.abs

/**
 * Which of the videos and GIFs in a page's text plays, as in the feed: one at a time, the one nearest the middle once it
 * has stayed there for a moment ([settledAutoplay]), and none while the page's own video ([isHeld]) is playing. One has
 * to show at least half of itself.
 */
@Stable
class InlineTurns internal constructor() {
    private val offCenter = mutableStateMapOf<String, Float>()
    private var current by mutableStateOf<String?>(null)

    /** The page's own video has the turn. */
    var isHeld by mutableStateOf(false)

    fun isTurnOf(id: String): Boolean = current == id

    /** [distance] of [id]'s middle from the window's; null while too little of it shows. */
    internal fun place(id: String, distance: Float?) {
        if (distance == null) offCenter.remove(id) else offCenter[id] = distance
    }

    internal suspend fun run() = snapshotFlow { if (isHeld) null else offCenter.minByOrNull { it.value }?.key }
        .settledAutoplay()
        .collect { current = it }
}

@Composable
fun rememberInlineTurns(): InlineTurns {
    val turns = remember { InlineTurns() }
    LaunchedEffect(turns) { turns.run() }
    return turns
}

/** Lets this layout have a turn as [id]; with [enabled] false it never plays. */
@Composable
internal fun Modifier.takesInlineTurns(turns: InlineTurns, id: String, enabled: Boolean): Modifier {
    if (!enabled) return this
    val window = LocalWindowInfo.current
    DisposableEffect(turns, id) { onDispose { turns.place(id, null) } }
    return onGloballyPositioned { coordinates ->
        val shown = coordinates.boundsInWindow()
        val visible = shown.height > 0f && shown.height >= coordinates.size.height / 2f
        turns.place(id, if (visible) abs(shown.center.y - window.containerSize.height / 2f) else null)
    }
}
