package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable

// Desktops are treated as unmetered; there's no portable way to ask the OS.
@Composable
actual fun rememberOnUnmeteredNetwork(): Boolean = true
