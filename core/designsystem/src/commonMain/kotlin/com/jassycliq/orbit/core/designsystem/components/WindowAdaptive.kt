package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import com.jassycliq.orbit.core.designsystem.theme.Dimens

/**
 * The window size + fold posture, provided once at the app root from the root layout's constraints (which
 * track resizes on every platform, unlike the window-info APIs on desktop). Screens feed it to
 * [orbitPaneDirective] to decide between one and two panes.
 */
val LocalWindowAdaptiveInfo = compositionLocalOf<WindowAdaptiveInfo> {
    error("LocalWindowAdaptiveInfo is provided by OrbitApp")
}

/**
 * How list-detail screens split the window into panes. Everything that depends on there being two panes (the
 * scaffolds, which elements fly) asks this one, so they always agree.
 */
@Composable
fun orbitPaneDirective(): PaneScaffoldDirective =
    calculatePaneScaffoldDirective(LocalWindowAdaptiveInfo.current).copy(horizontalPartitionSpacerSize = Dimens.space8)

/** Room for a list and its detail side by side. */
val PaneScaffoldDirective.isTwoPane: Boolean get() = maxHorizontalPartitions > 1

/** Snaps raw dimensions to the canonical Material breakpoints. */
fun windowSizeClassFor(width: Dp, height: Dp): WindowSizeClass =
    WindowSizeClass.BREAKPOINTS_V1.computeWindowSizeClass(widthDp = width.value, heightDp = height.value)
