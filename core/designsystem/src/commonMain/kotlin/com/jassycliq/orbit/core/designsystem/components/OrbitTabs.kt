package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonGroupDefaults // ds-wrapper
import androidx.compose.material3.PrimaryScrollableTabRow // ds-wrapper
import androidx.compose.material3.Tab // ds-wrapper
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton // ds-wrapper
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.theme.Dimens

/** A scrolling row of tabs (profile sections). */
@Composable
fun <T> OrbitTabRow(
    tabs: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    PrimaryScrollableTabRow(selectedTabIndex = tabs.indexOf(selected).coerceAtLeast(0), modifier = modifier, edgePadding = Dimens.pagePadding) {
        tabs.forEach { tab ->
            Tab(selected = tab == selected, onClick = rememberThrottleFirst(onClick = { onSelect(tab) }), text = { Text(label(tab), maxLines = 1) })
        }
    }
}

/**
 * M3 Expressive's connected button group for picking one of a few options (post kind, write/preview,
 * settings choices). Replaces segmented buttons: the selected option morphs to a rounder shape.
 */
@Composable
fun <T> OrbitChoiceGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillWidth: Boolean = true,
) {
    Row(
        if (fillWidth) modifier.fillMaxWidth() else modifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == selected,
                onCheckedChange = { onSelect(option) },
                enabled = enabled,
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = if (fillWidth) Modifier.weight(1f) else Modifier,
                content = { Text(label(option), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}
