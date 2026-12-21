package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.runtime.Composable

/** Desktop windows draw their own title bar, so there are no system bar icons to color. */
@Composable
actual fun SystemBarIcons(onDarkBackground: Boolean) = Unit
