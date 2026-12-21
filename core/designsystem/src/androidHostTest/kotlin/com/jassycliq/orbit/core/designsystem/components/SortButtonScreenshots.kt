package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import org.junit.Test

/** The Sort button shows the current sort's icon: one button per feed, search and comment sort. */
class SortButtonScreenshots : ScreenshotTest() {
    @Test
    fun sortButtons() = snapshot("sort_buttons", content = { Buttons() })

    @Test
    fun sortButtonsDark() = snapshot("sort_buttons_dark", dark = true, content = { Buttons() })

    @Composable
    private fun Buttons() {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            Text("Feed")
            FlowRow {
                FeedSort.entries.forEach { sort ->
                    SortSheetButton(FeedSort.entries, sort, label = { it.label() }, icon = { it.icon }, onSelect = { _, _ -> })
                }
            }
            Text("Search")
            FlowRow {
                SearchSort.entries.forEach { sort ->
                    SortSheetButton(SearchSort.entries, sort, label = { it.label() }, icon = { it.icon }, onSelect = { _, _ -> })
                }
            }
            Text("Comments")
            FlowRow {
                CommentSort.entries.forEach { sort ->
                    SortSheetButton(CommentSort.entries, sort, label = { it.label() }, icon = { it.icon }, onSelect = { _, _ -> })
                }
            }
        }
    }
}
