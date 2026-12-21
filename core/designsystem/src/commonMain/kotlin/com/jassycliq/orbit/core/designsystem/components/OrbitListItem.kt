package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material3.ListItem // ds-wrapper
import androidx.compose.material3.ListItemDefaults // ds-wrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow

/**
 * Orbit's list row. [onClick] makes the whole row the touch target; [transparent] drops the row's own
 * surface so it sits on a card or sheet; [selected] tints it as the row whose detail is open beside the list. Use the slot overload when the headline isn't plain text.
 */
@Composable
fun OrbitListItem(
    headline: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    supportingMaxLines: Int = Int.MAX_VALUE,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    transparent: Boolean = false,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    OrbitListItem(
        headline = { Text(headline) },
        modifier = modifier,
        supporting = supporting?.let { { Text(it, maxLines = supportingMaxLines, overflow = TextOverflow.Ellipsis) } },
        leading = leading,
        trailing = trailing,
        transparent = transparent,
        selected = selected,
        onClick = onClick,
    )
}

/** [OrbitListItem] with composable headline and supporting slots. */
@Composable
fun OrbitListItem(
    headline: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supporting: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    transparent: Boolean = false,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    ListItem(
        headlineContent = headline,
        supportingContent = supporting,
        leadingContent = leading,
        trailingContent = trailing,
        colors = when {
            selected -> ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            transparent -> ListItemDefaults.colors(containerColor = Color.Transparent)
            else -> ListItemDefaults.colors()
        },
        modifier = if (onClick != null) modifier.throttledClickable(onClick = onClick) else modifier,
    )
}
