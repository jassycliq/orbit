package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Scaffold // ds-wrapper
import androidx.compose.material3.SnackbarHost // ds-wrapper
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults // ds-wrapper
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.offset

/** How a screen's top bar reacts to its content scrolling. */
enum class OrbitTopBarScroll {
    /** The bar stays put (dialogs, forms). */
    Pinned,

    /** A large bar collapses to a single row and stays there (the default for lists). */
    Collapse,

    /** The bar slides fully away while scrolling down and returns on the first scroll up ("Hide Bars on Scroll"). */
    EnterAlways,
}

/** The scroll behavior for [OrbitTopBar]; hand the same value to [OrbitScaffold] so it gets the scroll events. */
@Composable
fun rememberOrbitTopBarScroll(kind: OrbitTopBarScroll = OrbitTopBarScroll.Collapse): TopAppBarScrollBehavior = when (kind) {
    OrbitTopBarScroll.Pinned -> TopAppBarDefaults.pinnedScrollBehavior()
    OrbitTopBarScroll.Collapse -> TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    OrbitTopBarScroll.EnterAlways -> TopAppBarDefaults.enterAlwaysScrollBehavior()
}

/**
 * Orbit's screen frame: Material's scaffold with the snackbar host built in and the top bar's scroll
 * behavior wired to the content, so a screen only names its bar, its FAB and a [SnackbarHostState].
 * [content] keeps clear of the bars with [scaffoldPadding].
 */
@Composable
fun OrbitScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    snackbar: SnackbarHostState? = null,
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (OrbitScaffoldPadding) -> Unit,
) {
    Scaffold(
        modifier = if (scrollBehavior != null) modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = { if (snackbar != null) SnackbarHost(snackbar) },
        floatingActionButton = floatingActionButton,
        content = { padding -> content(remember(padding) { OrbitScaffoldPadding(padding) }) },
    )
}

/**
 * The room an [OrbitScaffold]'s bars take from its content. A type of its own so that it can't go to `Modifier.padding`:
 * see [scaffoldPadding]. [values] is for a scrolling list's `contentPadding`, which moves with the list, and for insets.
 */
@Immutable
class OrbitScaffoldPadding internal constructor(val values: PaddingValues)

/**
 * Keeps content clear of its [OrbitScaffold]'s bars. A bar that collapses as the content scrolls moves the content just
 * like scrolling does, so this places it as motion. With `Modifier.padding` Compose takes every step for a new layout,
 * and a shared element still landing (media flying home from the viewer) springs after the page instead of moving with it.
 */
fun Modifier.scaffoldPadding(padding: OrbitScaffoldPadding): Modifier = layout { measurable, constraints ->
    val left = padding.values.calculateLeftPadding(layoutDirection).roundToPx()
    val top = padding.values.calculateTopPadding().roundToPx()
    val horizontal = left + padding.values.calculateRightPadding(layoutDirection).roundToPx()
    val vertical = top + padding.values.calculateBottomPadding().roundToPx()
    val placeable = measurable.measure(constraints.offset(-horizontal, -vertical))
    layout(constraints.constrainWidth(placeable.width + horizontal), constraints.constrainHeight(placeable.height + vertical)) {
        withMotionFrameOfReferencePlacement { placeable.place(left, top) }
    }
}

/** A snackbar host for screens drawn without [OrbitScaffold] (the media viewer's full-bleed pager). */
@Composable
fun OrbitSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier)
}
