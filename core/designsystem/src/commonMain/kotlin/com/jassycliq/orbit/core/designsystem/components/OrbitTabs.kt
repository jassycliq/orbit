package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material3.PrimaryScrollableTabRow // ds-wrapper
import androidx.compose.material3.Tab // ds-wrapper
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
