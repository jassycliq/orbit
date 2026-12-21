package com.jassycliq.orbit.core.keyboard

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusTarget

/**
 * For a list-detail pane: makes the pane itself the place focus lands when the pane scaffold moves focus to it
 * (it does whenever the panes change). Without it focus goes to the pane's first focusable, usually the top
 * bar's back button or a search field, where Return would press the button and letters would be typed.
 * Key presses still bubble from the pane to [KeyboardShortcutsHost].
 */
fun Modifier.keyboardPane(): Modifier = focusTarget()
