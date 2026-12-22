package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.theme.OrbitTheme
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import org.junit.Rule
import org.junit.Test

/** Switching between two items in the detail pane finds each one where it was left. */
class DetailPaneStateScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private var target by mutableStateOf("a")

    @Test
    fun comingBackToAnItemKeepsItsPlace() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            OrbitTheme {
                DetailPaneContent(target) { shown ->
                    LazyColumn(Modifier.height(200.dp), state = rememberLazyListState()) {
                        items(100, itemContent = { Text("$shown $it", Modifier.height(50.dp)) })
                    }
                }
            }
        }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(40)
        show("b")
        compose.onNodeWithText("b 0").assertIsDisplayed()
        show("a")
        compose.onNodeWithText("a 40").assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("a 40").assertIsDisplayed()
    }

    private fun show(item: String) {
        target = item
        compose.waitForIdle()
    }
}
