package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.runtime.Composable

/**
 * Asks the platform for status and navigation bar icons that read on a dark ([onDarkBackground]) or light
 * background, for as long as this is in composition.
 *
 * Requests stack per window: the one that entered composition last wins, and leaving composition hands the
 * bars back to the one below. [OrbitTheme] makes the bottom request from its own background, so the icons
 * follow Orbit's theme setting rather than the system's dark mode; a screen with its own backdrop (the
 * media viewer's black) makes another on top while it shows.
 */
@Composable
expect fun SystemBarIcons(onDarkBackground: Boolean)
