package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The guard every nav decoration puts around its screens: a screen takes taps while it shows, and none once it
 * is on its way out, but the decoration around it still gets them (a back swipe while media settles), and so
 * does the screen underneath when the decoration shares them ([shareInputWithScreenBelow]). The exit is held
 * part of the way with a seek, as a predictive back drag holds it. (Input only; no goldens.)
 */
class LeavingScreenGuardScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private val visibility = SeekableTransitionState(true)
    private lateinit var scope: CoroutineScope
    private var taps = 0
    private var belowTaps = 0
    private var swipes = 0

    @Test
    fun showingScreenTakesTaps() {
        start()
        compose.onRoot().performTouchInput { click() }
        assertEquals(1, taps)
    }

    @Test
    fun leavingScreenIgnoresTaps() {
        start()
        compose.runOnIdle { scope.launch { visibility.seekTo(HALF_WAY, targetState = false) } }
        compose.waitForIdle()
        compose.onRoot().performTouchInput { click() }
        assertEquals(0, taps)
    }

    /** A back drag let go of halfway: the screen comes back and takes taps again. */
    @Test
    fun cancelledExitTakesTapsAgain() {
        start()
        compose.runOnIdle { scope.launch { visibility.seekTo(HALF_WAY, targetState = false) } }
        compose.waitForIdle()
        compose.runOnIdle { scope.launch { visibility.snapTo(true) } }
        compose.waitForIdle()
        compose.onRoot().performTouchInput { click() }
        assertEquals(1, taps)
    }

    /** The decoration's swipe (a tab's back swipe) still gets a drag that starts on the leaving screen. */
    @Test
    fun leavingScreenLeavesSwipesToDecoration() {
        start()
        compose.runOnIdle { scope.launch { visibility.seekTo(HALF_WAY, targetState = false) } }
        compose.waitForIdle()
        compose.onRoot().performTouchInput { swipeRight() }
        assertEquals(1, swipes)
        assertEquals(0, taps)
    }

    /** While it shows, the screen's own touches don't leak to the screen underneath. */
    @Test
    fun showingScreenCoversScreenBelow() {
        start()
        compose.onRoot().performTouchInput { click() }
        assertEquals(1, taps)
        assertEquals(0, belowTaps)
    }

    /** Drawn over the screen it returns to (the media overlay closing): the screen underneath takes the tap. */
    @Test
    fun screenBelowTakesTapsWhileTopScreenLeaves() {
        start()
        compose.runOnIdle { scope.launch { visibility.seekTo(HALF_WAY, targetState = false) } }
        compose.waitForIdle()
        compose.onRoot().performTouchInput { click() }
        assertEquals(0, taps)
        assertEquals(1, belowTaps)
    }

    private fun start() {
        compose.setContent {
            scope = rememberCoroutineScope()
            val transition = rememberTransition(visibility)
            // The decoration: a swipe around both screens, and a screen under the one that leaves.
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { swipes++ }) { _, _ -> } }) {
                Box(Modifier.fillMaxSize().throttledClickable { belowTaps++ })
                transition.AnimatedVisibility(
                    visible = { it },
                    modifier = Modifier.shareInputWithScreenBelow(enabled = !transition.targetState),
                    // A fade only, so the leaving screen keeps its full size under the tap.
                    enter = fadeIn(),
                    exit = fadeOut(),
                    content = { LeavingScreenGuard(this, content = { Box(Modifier.fillMaxSize().throttledClickable { taps++ }) }) },
                )
            }
        }
    }

    private companion object {
        const val HALF_WAY = 0.5f
    }
}
