package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.ui.Modifier

/** Keeps drags that start here from being the system's back gesture, for a control that is dragged sideways near an edge. */
expect fun Modifier.excludeFromSystemGestures(): Modifier
