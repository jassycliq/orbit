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
 * Scrolling tabs (profile sections, inbox boxes): plain underline under the selected label, with the selection
 * at the start, in the middle and past the edge (scrolled into view).
 */
class TabRowScreenshots : ScreenshotTest() {
    private val sections = listOf("Overview", "Posts", "Comments", "Saved", "Upvoted", "Downvoted", "Hidden")
    private val boxes = listOf("All", "Unread", "Messages", "Comment replies", "Post replies", "Mentions", "Sent")

    @Test
    fun tabs() = screenSnapshot("tab_row", content = { Rows() })

    @Test
    fun tabsDark() = screenSnapshot("tab_row_dark", dark = true, content = { Rows() })

    @Composable
    private fun Rows() {
        Column(Modifier.padding(vertical = Dimens.pagePadding), verticalArrangement = Arrangement.spacedBy(Dimens.space16)) {
            listOf("Overview", "Comments", "Hidden").forEach { selected ->
                OrbitTabRow(tabs = sections, selected = selected, label = { it }, onSelect = {})
            }
            listOf("All", "Comment replies", "Sent").forEach { selected ->
                OrbitTabRow(tabs = boxes, selected = selected, label = { it }, onSelect = {})
            }
        }
    }
}
