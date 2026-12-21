package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Badge // ds-wrapper
import androidx.compose.material3.BadgedBox // ds-wrapper
import androidx.compose.material3.HorizontalDivider // ds-wrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider // ds-wrapper
import androidx.compose.material3.Switch // ds-wrapper
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * A switch. Pass a null [onCheckedChange] when the whole row toggles (see the settings rows), so TalkBack
 * reads one control rather than two.
 */
@Composable
fun OrbitSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
}

/** A continuous slider from 0 to 1 (video scrubbing). [onValueChangeFinished] runs when the drag or tap ends. */
@Suppress("DEPRECATION") // The value overload maps straight onto a player's progress; no SliderState to sync.
@Composable
fun OrbitSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    Slider(value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled, onValueChangeFinished = onValueChangeFinished)
}

/** Divider weights: between sections, between list rows, or the faint rule between comments. */
enum class OrbitDividerStyle { Section, ListRow, Faint }

@Composable
fun OrbitDivider(modifier: Modifier = Modifier, style: OrbitDividerStyle = OrbitDividerStyle.Section) {
    HorizontalDivider(modifier, color = style.color())
}

@Composable
private fun OrbitDividerStyle.color(): Color = when (this) {
    OrbitDividerStyle.Section -> MaterialTheme.colorScheme.outlineVariant
    OrbitDividerStyle.ListRow -> MaterialTheme.colorScheme.surfaceContainerHighest
    OrbitDividerStyle.Faint -> MaterialTheme.colorScheme.surfaceContainerHigh
}

/** Draws [badge] (a count such as "3" or "99+") on [content]'s corner; no badge when it's null. */
@Composable
fun OrbitBadgedBox(badge: String?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (badge == null) {
        Box(modifier = modifier, content = { content() })
    } else {
        BadgedBox(badge = { Badge(content = { Text(badge) }) }, modifier = modifier, content = { content() })
    }
}
