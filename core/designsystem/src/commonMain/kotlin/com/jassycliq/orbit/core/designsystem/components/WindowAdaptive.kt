package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.navigation.LocalDetailsBeside

/**
 * The window size + fold posture, provided once at the app root from the root layout's constraints (which
 * track resizes on every platform, unlike the window-info APIs on desktop).
 */
val LocalWindowAdaptiveInfo = compositionLocalOf<WindowAdaptiveInfo> {
    error("LocalWindowAdaptiveInfo is provided by OrbitApp")
}

/** Provides [info], and with it where lists open their items ([LocalDetailsBeside]), so what opens them and what shows them agree. */
@Composable
fun ProvideWindowAdaptiveInfo(info: WindowAdaptiveInfo, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalWindowAdaptiveInfo provides info,
        content = { CompositionLocalProvider(LocalDetailsBeside provides isTwoPaneWindow(), content = content) },
    )
}

/**
 * How the window splits into panes. The two-pane layout ([OrbitListDetail]) and the shared elements both go by
 * this one, so they always agree.
 */
@Composable
internal fun orbitPaneDirective(): PaneScaffoldDirective =
    calculatePaneScaffoldDirective(LocalWindowAdaptiveInfo.current).copy(horizontalPartitionSpacerSize = Dimens.space8)

/** Room for a list and its detail side by side. */
internal val PaneScaffoldDirective.isTwoPane: Boolean get() = maxHorizontalPartitions > 1

/** Whether lists show what they open beside them here ([OrbitListDetail]) rather than on a page over them. */
@Composable
fun isTwoPaneWindow(): Boolean = orbitPaneDirective().isTwoPane

/** Snaps raw dimensions to the canonical Material breakpoints. */
fun windowSizeClassFor(width: Dp, height: Dp): WindowSizeClass =
    WindowSizeClass.BREAKPOINTS_V1.computeWindowSizeClass(widthDp = width.value, heightDp = height.value)
