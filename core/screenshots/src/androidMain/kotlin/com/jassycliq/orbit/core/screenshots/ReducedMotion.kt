package com.jassycliq.orbit.core.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage

/**
 * The system's "Remove animations" (animator duration scale 0). Pass it as the compose rule's effect context,
 * `createComposeRule(effectContext = NoMotion)`, to render the app the way a reduced-motion user sees it.
 */
object NoMotion : MotionDurationScale {
    override val scaleFactor: Float get() = 0f
}

/**
 * Reduced-motion check (design/MOTION_AUDIT.md M25): renders [content] with [toggle] false, flips it, runs
 * [frames] frames (far shorter than any spring in `OrbitMotion`) and captures `<name>.png`. Under [NoMotion]
 * every spring settles in that time, so the golden must show the end state, not a half-faded one. Pass
 * [beforeFlip] to drive the change with input instead of [toggle].
 */
fun ComposeContentTestRule.snapshotFramesAfter(
    name: String,
    toggle: MutableState<Boolean>?,
    frames: Int = 2,
    dark: Boolean = false,
    beforeFlip: ComposeContentTestRule.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    mainClock.autoAdvance = false
    setContent { OrbitSurface(dark = dark, pureBlack = false, content = content) }
    mainClock.advanceTimeBy(SETTLE_MS)
    beforeFlip()
    if (toggle != null) {
        runOnUiThread {
            toggle.value = true
            Snapshot.sendApplyNotifications()
        }
    }
    repeat(frames) { mainClock.advanceTimeByFrame() }
    onRoot().captureRoboImage(goldenPath(name))
}

private const val SETTLE_MS = 2_000L
