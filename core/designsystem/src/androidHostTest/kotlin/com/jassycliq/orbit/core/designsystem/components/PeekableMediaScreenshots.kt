package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Taps on a thumbnail ([PeekableMedia]). */
class PeekableMediaScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    /** A row redrawn between press and release (the viewer landing on it, its post marked read) still opens on release. */
    @Test
    fun tapSurvivesRecomposition() {
        var version by mutableIntStateOf(0)
        val opened = mutableListOf<Int>()
        compose.setContent {
            val current = version
            PeekableMedia(
                peekUrl = null,
                onOpen = { opened += current },
                modifier = Modifier.testTag(TAG),
                content = { Box(Modifier.size(80.dp)) },
            )
        }
        compose.onNodeWithTag(TAG).performTouchInput { down(center) }
        compose.runOnIdle { version = 1 }
        compose.waitForIdle()
        compose.onNodeWithTag(TAG).performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(listOf(1), opened)
    }

    private companion object {
        const val TAG = "thumbnail"
    }
}
