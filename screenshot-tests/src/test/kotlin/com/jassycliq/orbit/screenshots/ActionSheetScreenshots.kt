package com.jassycliq.orbit.screenshots

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.SheetAction
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.model.FeedSort
import org.junit.Test

/** The shared action sheet that replaced the dropdown menus: icon rows, a checked choice, a destructive row. */
class ActionSheetScreenshots : ScreenshotTest() {
    @Test
    fun postActions() = screenSnapshot("action_sheet_post") {
        ActionSheet(
            title = "A post title long enough to need the whole width of the sheet",
            onDismiss = {},
            actions = listOf(
                SheetAction("Upvote", Icons.Filled.KeyboardArrowUp) {},
                SheetAction("Save", Icons.Filled.Star) {},
                SheetAction("Reply", Icons.Filled.Edit) {},
                SheetAction("New post", Icons.Filled.Add) {},
                SheetAction("Open in browser", Icons.AutoMirrored.Filled.ExitToApp) {},
                SheetAction("Delete", Icons.Filled.Delete, destructive = true) {},
            ),
        )
    }

    @Test
    fun sortDark() = screenSnapshot("action_sheet_sort_dark", dark = true) {
        ActionSheet(
            title = "Sort by",
            onDismiss = {},
            actions = FeedSort.entries.map { sort ->
                SheetAction(
                    sort.label(),
                    supportingText = if (sort.supportsTimeRange) "Choose a time range" else null,
                    selected = sort == FeedSort.Hot,
                ) {}
            },
        )
    }
}
