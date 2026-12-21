package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import kotlin.math.abs

/**
 * Whether the app's bottom navigation bar is showing. Apollo's "Hide Bars on Scroll" hides it while you
 * scroll down a feed and brings it back when you scroll up. The tab shell provides one; screens drive it.
 */
@Stable
class BarsVisibility {
    var visible by mutableStateOf(true)
}

val LocalBarsVisibility = staticCompositionLocalOf<BarsVisibility?> { null }

/**
 * A nested-scroll connection that hides the bars after a downward scroll of [threshold] px and shows them
 * after an upward one. When [enabled] is false, or the caller leaves composition, the bars come back.
 */
@Composable
fun rememberHideBarsOnScroll(enabled: Boolean, threshold: Float = 24f): NestedScrollConnection {
    val bars = LocalBarsVisibility.current
    val isEnabled by rememberUpdatedState(enabled)
    DisposableEffect(bars, enabled) {
        if (!enabled) bars?.visible = true
        onDispose { bars?.visible = true }
    }
    return remember(bars) {
        object : NestedScrollConnection {
            private var travel = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (bars == null || !isEnabled || available.y == 0f) return Offset.Zero
                // Reset when the direction flips so a small reversal is enough to toggle.
                if (travel != 0f && (travel > 0) != (available.y > 0)) travel = 0f
                travel += available.y
                if (abs(travel) >= threshold) {
                    bars.visible = travel > 0 // finger moving down = scrolling up = show
                    travel = 0f
                }
                return Offset.Zero
            }
        }
    }
}
