package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Scaffold // ds-wrapper
import androidx.compose.material3.SnackbarHost // ds-wrapper
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults // ds-wrapper
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll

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
 */
@Composable
fun OrbitScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    snackbar: SnackbarHostState? = null,
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = if (scrollBehavior != null) modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = { if (snackbar != null) SnackbarHost(snackbar) },
        floatingActionButton = floatingActionButton,
        content = content,
    )
}

/** A snackbar host for screens drawn without [OrbitScaffold] (the media viewer's full-bleed pager). */
@Composable
fun OrbitSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier)
}
