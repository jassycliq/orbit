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
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.sort
import com.jassycliq.orbit.core.designsystem.resources.sort_by
import com.jassycliq.orbit.core.designsystem.resources.sort_choose_time_range
import com.jassycliq.orbit.core.designsystem.resources.sort_time_range_title
import com.jassycliq.orbit.core.model.TimeRange
import org.jetbrains.compose.resources.stringResource

/**
 * The Sort button shared by the feed, profile and comments: an [ActionSheet] of [options] with the
 * current one checked. Picking a sort that [needsTimeRange] opens a second sheet of time ranges, as in
 * Apollo (limited to [timeRanges]), and [onSelect] gets the range (null for sorts without one).
 */
@Composable
fun <S> SortSheetButton(
    options: List<S>,
    current: S,
    label: @Composable (S) -> String,
    onSelect: (S, TimeRange?) -> Unit,
    modifier: Modifier = Modifier,
    currentTimeRange: TimeRange? = null,
    needsTimeRange: (S) -> Boolean = { false },
    timeRanges: List<TimeRange> = TimeRange.entries,
) {
    var open by remember { mutableStateOf(false) }
    // Boxed so a nullable S still reads as "no pending sort" when the box is null.
    var timeFor by remember { mutableStateOf<Pending<S>?>(null) }
    IconButton(
        onClick = { open = true },
        modifier = modifier,
        content = { Icon(Icons.Filled.KeyboardArrowDown, stringResource(Res.string.sort)) },
    )
    if (open) {
        val chooseTimeRange = stringResource(Res.string.sort_choose_time_range)
        ActionSheet(
            title = stringResource(Res.string.sort_by),
            onDismiss = { open = false },
            actions = options.map { option ->
                SheetAction(
                    label = label(option),
                    supportingText = if (needsTimeRange(option)) chooseTimeRange else null,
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
            title = stringResource(Res.string.sort_time_range_title, label(sort)),
            onDismiss = { timeFor = null },
            actions = timeRanges.map { range ->
                SheetAction(
                    label = range.label(),
                    icon = Icons.Filled.DateRange,
                    selected = sort == current && range == currentTimeRange,
                ) { onSelect(sort, range) }
            },
        )
    }
}

private class Pending<S>(val sort: S)
