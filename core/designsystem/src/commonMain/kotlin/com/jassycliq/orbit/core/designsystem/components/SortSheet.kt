package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.model.TimeRange

/**
 * The Sort button shared by the feed, profile and comments: an [ActionSheet] of [options] with the
 * current one checked. Picking a sort that [needsTimeRange] opens a second sheet of time ranges, as in
 * Apollo, and [onSelect] gets the range (null for sorts without one).
 */
@Composable
fun <S> SortSheetButton(
    options: List<S>,
    current: S,
    label: (S) -> String,
    onSelect: (S, TimeRange?) -> Unit,
    modifier: Modifier = Modifier,
    currentTimeRange: TimeRange? = null,
    needsTimeRange: (S) -> Boolean = { false },
) {
    var open by remember { mutableStateOf(false) }
    // Boxed so a nullable S still reads as "no pending sort" when the box is null.
    var timeFor by remember { mutableStateOf<Pending<S>?>(null) }
    IconButton(onClick = { open = true }, modifier = modifier) { Icon(Icons.Filled.KeyboardArrowDown, "Sort") }
    if (open) {
        ActionSheet(
            title = "Sort by",
            onDismiss = { open = false },
            actions = options.map { option ->
                SheetAction(
                    label = label(option),
                    supportingText = if (needsTimeRange(option)) "Choose a time range" else null,
                    selected = option == current,
                ) {
                    if (needsTimeRange(option)) timeFor = Pending(option) else onSelect(option, null)
                }
            },
        )
    }
    timeFor?.let { pending ->
        val sort = pending.sort
        ActionSheet(
            title = "${label(sort)} from",
            onDismiss = { timeFor = null },
            actions = TimeRange.entries.map { range ->
                SheetAction(
                    label = range.label,
                    icon = Icons.Filled.DateRange,
                    selected = sort == current && range == currentTimeRange,
                ) { onSelect(sort, range) }
            },
        )
    }
}

private class Pending<S>(val sort: S)
