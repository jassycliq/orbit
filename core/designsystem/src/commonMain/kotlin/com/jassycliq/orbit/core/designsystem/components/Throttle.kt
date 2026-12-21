package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable // ds-wrapper
import androidx.compose.foundation.combinedClickable // ds-wrapper
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.jassycliq.orbit.core.model.ThrottleFirst

/** How long a tapped control ignores further taps. Tests can provide `Duration.ZERO` to turn throttling off. */
val LocalClickThrottleWindow = staticCompositionLocalOf { ThrottleFirst.DEFAULT_WINDOW }

/**
 * Wraps [onClick] in a [ThrottleFirst] gate that lives as long as the call site: the first tap acts at once
 * and repeats inside the window are dropped. Every Orbit button and [throttledClickable] goes through this;
 * call it directly for a control that only takes a lambda (a navigation item, a list row's callback).
 */
@Composable
fun rememberThrottleFirst(onClick: () -> Unit): () -> Unit {
    val window = LocalClickThrottleWindow.current
    val latest by rememberUpdatedState(onClick)
    return remember(window) {
        val gate = ThrottleFirst(window)
        val throttled: () -> Unit = { gate { latest() } }
        throttled
    }
}

/** [clickable] with throttleFirst on the click, for rows and other tappable surfaces that aren't buttons. */
@Composable
fun Modifier.throttledClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = clickable(enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = rememberThrottleFirst(onClick))

/**
 * [combinedClickable] with throttleFirst on the tap. Long and double presses are deliberate, so they pass
 * straight through.
 */
@Composable
fun Modifier.throttledCombinedClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = combinedClickable(
    enabled = enabled,
    onClickLabel = onClickLabel,
    role = role,
    onLongClickLabel = onLongClickLabel,
    onLongClick = onLongClick,
    onDoubleClick = onDoubleClick,
    onClick = rememberThrottleFirst(onClick),
)

/**
 * Same, for a call site that sets its own interaction source and indication (a nav item's label, or a
 * surface that reads the press for [com.jassycliq.orbit.core.designsystem.theme.pressScale]).
 */
@Composable
fun Modifier.throttledCombinedClickable(
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = combinedClickable(
    interactionSource = interactionSource,
    indication = indication,
    onClickLabel = onClickLabel,
    onLongClickLabel = onLongClickLabel,
    onLongClick = onLongClick,
    onClick = rememberThrottleFirst(onClick),
)

