package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The guard every nav decoration puts around its screens: a screen takes taps while it shows, and none once it
 * is on its way out. The exit is held part of the way with a seek, as a predictive back drag holds it.
 * (Input only; no goldens.)
 */
class LeavingScreenGuardScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private val visibility = SeekableTransitionState(true)
    private lateinit var scope: CoroutineScope
    private var taps = 0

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

    private fun start() {
        compose.setContent {
            scope = rememberCoroutineScope()
            val transition = rememberTransition(visibility)
            Box(Modifier.fillMaxSize()) {
                transition.AnimatedVisibility(
                    visible = { it },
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
