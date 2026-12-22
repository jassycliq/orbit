package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/** Pulling a list down refreshes it, except in a sheet, where the pull moves the sheet. (Input only; no goldens.) */
class PullToRefreshScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private var refreshes = 0
    private var dismisses = 0

    @Test
    fun pullRefreshes() {
        compose.setContent(composable = { OrbitSurface(dark = false, pureBlack = false, content = { RefreshableList() }) })
        compose.onNodeWithTag(LIST).performTouchInput { swipeDown() }
        compose.waitForIdle()
        assertEquals(1, refreshes)
    }

    @Test
    fun pullInSheetCollapsesThenClosesIt() = pullInSheet()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun pullInSheetCollapsesThenClosesItFoldable() = pullInSheet()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun pullInSheetCollapsesThenClosesItTablet() = pullInSheet()

    private fun pullInSheet() {
        compose.setContent {
            OrbitSurface(
                dark = false,
                pureBlack = false,
                content = { OrbitBottomSheet(onDismiss = { dismisses++ }, content = { RefreshableList() }) },
            )
        }
        compose.waitForIdle()
        val partial = listTop()
        // Slow drags, so where the sheet ends up depends on the distance.
        compose.onNodeWithTag(LIST).performTouchInput { swipeUp(startY = height * 0.4f, endY = 0f, durationMillis = DRAG_MS) }
        compose.waitForIdle()
        val expanded = listTop()
        assertTrue("a drag up expands the sheet: $partial to $expanded", expanded < partial)
        compose.onNodeWithTag(LIST).performTouchInput { swipeDown(startY = height * 0.1f, endY = height * 0.5f, durationMillis = DRAG_MS) }
        compose.waitForIdle()
        assertEquals("a pull down collapses it", partial, listTop(), 1f)
        assertEquals(0, dismisses)
        compose.onNodeWithTag(LIST).performTouchInput { swipeDown(startY = height * 0.05f, endY = height * 0.5f, durationMillis = DRAG_MS) }
        compose.waitForIdle()
        assertEquals("another closes it", 1, dismisses)
        assertEquals(0, refreshes)
    }

    private fun listTop() = compose.onNodeWithTag(LIST).getUnclippedBoundsInRoot().top.value

    @Composable
    private fun RefreshableList() {
        OrbitPullToRefresh(isRefreshing = false, onRefresh = { refreshes++ }, modifier = Modifier.fillMaxWidth().fillMaxHeight(0.9f)) {
            LazyColumn(Modifier.testTag(LIST).fillMaxWidth().fillMaxHeight()) {
                items(ROWS, itemContent = { Text("Row $it") })
            }
        }
    }

    private companion object {
        const val LIST = "list"
        const val ROWS = 100
        const val DRAG_MS = 600L
    }
}
