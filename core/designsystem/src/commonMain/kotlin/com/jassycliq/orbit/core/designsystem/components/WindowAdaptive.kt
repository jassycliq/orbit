package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass

/**
 * The window size + fold posture, provided once at the app root from the root layout's constraints (which
 * track resizes on every platform, unlike the window-info APIs on desktop). Screens feed it to
 * `calculatePaneScaffoldDirective` to decide between one and two panes.
 */
val LocalWindowAdaptiveInfo = compositionLocalOf<WindowAdaptiveInfo> {
    error("LocalWindowAdaptiveInfo is provided by OrbitApp")
}

/** Snaps raw dimensions to the canonical Material breakpoints. */
fun windowSizeClassFor(width: Dp, height: Dp): WindowSizeClass =
    WindowSizeClass.BREAKPOINTS_V1.computeWindowSizeClass(widthDp = width.value, heightDp = height.value)
