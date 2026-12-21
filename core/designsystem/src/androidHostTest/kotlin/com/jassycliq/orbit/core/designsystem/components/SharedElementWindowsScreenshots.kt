@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
import org.junit.Rule
import org.junit.Test

/**
 * Crash in 0.1.23: the media viewer's comments sheet runs the post screen in a bottom sheet (its own window)
 * while the same post is open behind the viewer. Both carry the post title's shared key, so the flight
 * matched an element outside the host's layout and Compose threw "layouts are not part of the same
 * hierarchy" mid-frame. Elements in another window must stay out of flights. (Named *Screenshots because
 * androidHostTest runs only those classes; this one needs Robolectric's real dialog windows, not a golden.)
 */
class SharedElementWindowsScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    /** The designsystem sheet marks its content (also covers platforms whose popups share a window object). */
    @Test
    fun sheetOverMatchingElementDoesNotCrash() = flip(
        to = { OrbitBottomSheet(onDismiss = {}, fullHeight = true, content = { Element() }) },
    )

    /** Any other window (a raw dialog here) is caught by the window check alone. */
    @Test
    fun dialogOverMatchingElementDoesNotCrash() = flip(to = { Dialog(onDismissRequest = {}, content = { Element() }) })

    @Composable
    private fun Element() {
        Box(Modifier.size(48.dp).orbitSharedBounds(KEY))
    }

    /** A screen push the way Circuit's animated decorator does it: each side gets the Navigation scope. */
    @Composable
    private fun Push(pushed: Boolean, from: @Composable () -> Unit, to: @Composable () -> Unit) {
        OrbitSharedElementLayout {
            AnimatedContent(
                pushed,
                transitionSpec = { fadeIn(tween(TRANSITION_MS)) togetherWith fadeOut(tween(TRANSITION_MS)) },
                content = { top -> ProvideAnimatedTransitionScope(Navigation, this, content = { if (top) to() else from() }) },
            )
        }
    }

    /**
     * Settles a screen showing the element, pushes [to] over it (which opens another window holding the same
     * key, like the comments sheet over an open post), and runs frames through the whole transition.
     */
    private fun flip(to: @Composable () -> Unit) {
        val flipped: MutableState<Boolean> = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent(composable = { OrbitSurface(dark = false, pureBlack = false, content = { Push(flipped.value, from = { Element() }, to = to) }) })
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.runOnUiThread {
            flipped.value = true
            Snapshot.sendApplyNotifications()
        }
        repeat(FRAMES) {
            compose.mainClock.advanceTimeByFrame()
            // The other window lays out on its own looper turn: let it run each frame.
            compose.waitForIdle()
        }
        compose.waitForIdle()
    }

    private companion object {
        const val KEY = "post-title"
        const val SETTLE_MS = 1_000L
        const val FRAMES = 90
        const val TRANSITION_MS = 1_000
    }
}
