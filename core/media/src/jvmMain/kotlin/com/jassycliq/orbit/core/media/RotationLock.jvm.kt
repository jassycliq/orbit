package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable

/** Desktop windows don't rotate. */
@Composable
actual fun SmartRotationLock(enabled: Boolean) = Unit
