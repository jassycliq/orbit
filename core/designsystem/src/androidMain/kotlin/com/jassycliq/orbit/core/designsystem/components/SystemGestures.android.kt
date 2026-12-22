package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.Modifier

actual fun Modifier.excludeFromSystemGestures(): Modifier = systemGestureExclusion()
