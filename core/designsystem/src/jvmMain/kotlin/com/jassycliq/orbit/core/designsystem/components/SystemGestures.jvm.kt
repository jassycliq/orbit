package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.ui.Modifier

/** Desktop has no edge gestures. */
actual fun Modifier.excludeFromSystemGestures(): Modifier = this
