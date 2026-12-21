package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip // ds-wrapper
import androidx.compose.material3.FilterChip // ds-wrapper
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip // ds-wrapper
import androidx.compose.material3.SuggestionChip // ds-wrapper
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * A toggle or one-of-many chip (inbox boxes, saved categories, NSFW/Spoiler). [showCheck] draws the
 * selected check, for chips that toggle on their own; [trailingIcon] hints at a follow-up picker.
 */
@Composable
fun OrbitFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showCheck: Boolean = false,
    trailingIcon: ImageVector? = null,
) {
    FilterChip(
        selected = selected,
        onClick = rememberThrottleFirst(onClick),
        label = { Text(label, maxLines = 1) },
        modifier = modifier,
        enabled = enabled,
        leadingIcon = if (showCheck && selected) ({ Icon(Icons.Filled.Check, contentDescription = null) }) else null,
        trailingIcon = trailingIcon?.let { { Icon(it, contentDescription = null) } },
    )
}

/** A tappable suggestion (r/ and u/ autocomplete). */
@Composable
fun OrbitSuggestionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    SuggestionChip(onClick = rememberThrottleFirst(onClick), label = { Text(label, maxLines = 1) }, modifier = modifier, icon = icon)
}

/** An entered value with a remove button (filter keywords); [removeLabel] names the remove action for TalkBack. */
@Composable
fun OrbitInputChip(
    label: String,
    removeLabel: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InputChip(
        selected = false,
        onClick = rememberThrottleFirst(onRemove),
        label = { Text(label, maxLines = 1) },
        modifier = modifier,
        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = removeLabel) },
    )
}

/** A non-interactive tag in chip form (post flags such as NSFW or Spoiler). */
@Composable
fun OrbitTagChip(label: String, modifier: Modifier = Modifier) {
    AssistChip(onClick = {}, label = { Text(label, maxLines = 1) }, modifier = modifier, enabled = true)
}
