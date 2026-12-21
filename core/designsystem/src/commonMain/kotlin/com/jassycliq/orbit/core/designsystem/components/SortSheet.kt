package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.sort_current
import com.jassycliq.orbit.core.designsystem.resources.sort_by
import com.jassycliq.orbit.core.designsystem.resources.sort_choose_time_range
import com.jassycliq.orbit.core.designsystem.resources.sort_time_range_title
import com.jassycliq.orbit.core.designsystem.resources.sort_with_time_range
import com.jassycliq.orbit.core.model.TimeRange
import org.jetbrains.compose.resources.stringResource

/**
 * The Sort button shared by the feed, search results and profile: it shows the [icon] of the [current] sort
 * (cross-fading when it changes) and opens an [ActionSheet] of [options], each with its icon, the current one checked. Picking a sort that [needsTimeRange] opens a second sheet of time ranges, as in
 * Apollo (limited to [timeRanges]), and [onSelect] gets the range (null for sorts without one).
 */
@Composable
fun <S> SortSheetButton(
    options: List<S>,
    current: S,
    label: @Composable (S) -> String,
    icon: (S) -> ImageVector,
    onSelect: (S, TimeRange?) -> Unit,
    modifier: Modifier = Modifier,
    currentTimeRange: TimeRange? = null,
    needsTimeRange: (S) -> Boolean = { false },
    timeRanges: List<TimeRange> = TimeRange.entries,
) {
    var open by remember { mutableStateOf(false) }
    // Boxed so a nullable S still reads as "no pending sort" when the box is null.
    var timeFor by remember { mutableStateOf<Pending<S>?>(null) }
    val currentLabel = if (currentTimeRange != null && needsTimeRange(current)) {
        stringResource(Res.string.sort_with_time_range, label(current), currentTimeRange.label())
    } else {
        label(current)
    }
    val description = stringResource(Res.string.sort_current, currentLabel)
    OrbitIconButton(
        onClick = { open = true },
        modifier = modifier,
        content = { OrbitCrossfade(targetState = icon(current), fast = true, content = { Icon(it, description) }) },
    )
    if (open) {
        val chooseTimeRange = stringResource(Res.string.sort_choose_time_range)
        ActionSheet(
            title = stringResource(Res.string.sort_by),
            onDismiss = { open = false },
            actions = options.map { option ->
                SheetAction(
                    label = label(option),
                    icon = icon(option),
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
