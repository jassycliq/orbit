package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet // ds-wrapper
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState // ds-wrapper
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.theme.Dimens

/**
 * Orbit's modal bottom sheet, for pickers and short forms (flair, inbox reply). Menus use [ActionSheet]
 * instead. [title] is drawn in the sheet's title style; [fullHeight] opens the sheet fully expanded, for
 * forms whose keyboard would otherwise cover a half-open sheet.
 */
@Composable
fun OrbitBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    fullHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = fullHeight)
    ModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier, sheetState = sheetState) {
        // The sheet is its own window: a screen run inside it (the viewer's comments) must not fly.
        NoSharedElements {
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8),
                )
            }
            content()
        }
    }
}
