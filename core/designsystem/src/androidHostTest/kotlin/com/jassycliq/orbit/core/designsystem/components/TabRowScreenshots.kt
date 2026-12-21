package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.screenSnapshot
import org.junit.Test

/**
 * Profile-style tabs (plain underline under the selected label) and the scrolling choice group used for
 * inbox boxes, with the selection at the start, in the middle and past the edge (scrolled into view).
 */
class TabRowScreenshots : ScreenshotTest() {
    private val sections = listOf("Overview", "Posts", "Comments", "Saved", "Upvoted", "Downvoted", "Hidden")
    private val boxes = listOf("All", "Unread", "Messages", "Comment replies", "Post replies", "Mentions", "Sent")

    @Test
    fun tabsAndScrollingChoices() = screenSnapshot("tab_row", content = { Rows() })

    @Test
    fun tabsAndScrollingChoicesDark() = screenSnapshot("tab_row_dark", dark = true, content = { Rows() })

    @Composable
    private fun Rows() {
        Column(Modifier.padding(vertical = Dimens.pagePadding), verticalArrangement = Arrangement.spacedBy(Dimens.space16)) {
            listOf("Overview", "Comments", "Hidden").forEach { selected ->
                OrbitTabRow(tabs = sections, selected = selected, label = { it }, onSelect = {})
            }
            listOf("All", "Comment replies", "Sent").forEach { selected ->
                OrbitScrollingChoiceGroup(options = boxes, selected = selected, label = { it }, onSelect = {})
            }
        }
    }
}
