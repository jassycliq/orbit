package com.jassycliq.orbit.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.slack.circuit.foundation.internal.PredictiveBackEventHandler
import com.slack.circuit.runtime.InternalCircuitApi
import kotlin.math.abs

/**
 * Handles system back (and predictive back's completion) while [enabled], through the same navigation
 * event dispatcher Circuit's navigation uses, so it takes part in the same ordering: of the enabled handlers,
 * the one registered last wins.
 *
 * [onProgress] gets how far a back gesture has come (0..1), for a preview; [onCancel] says it was given up.
 */
@OptIn(InternalCircuitApi::class)
@Composable
fun OrbitBackHandler(enabled: Boolean, onProgress: (Float) -> Unit = {}, onCancel: () -> Unit = {}, onBack: () -> Unit) {
    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentOnCancel by rememberUpdatedState(onCancel)
    val currentOnBack by rememberUpdatedState(onBack)
    PredictiveBackEventHandler(
        isEnabled = enabled,
        // Negative from the right edge; which side it came from doesn't matter here.
        onBackProgress = { progress, _ -> currentOnProgress(abs(progress)) },
        onBackCancelled = { currentOnCancel() },
        onBackCompleted = { currentOnBack() },
    )
}

/**
 * Turns off every back handler composed in [content] (decorations, screens, [OrbitBackHandler]s) while
 * [enabled] is false, however late they were registered. For a screen that something else covers and owns
 * back for, like the screen under an overlay: back handlers go by registration order, so without this a tab
 * composed (or re-registered) after the overlay opened would take back from it.
 */
@Composable
fun BackHandlersEnabled(enabled: Boolean, content: @Composable () -> Unit) {
    val parent = LocalNavigationEventDispatcherOwner.current
    if (parent == null) {
        content()
        return
    }
    val dispatcher = remember(parent) { NavigationEventDispatcher(parent = parent.navigationEventDispatcher) }
    // Applied with the composition that changes it, so no frame passes with the old state.
    SideEffect { dispatcher.isEnabled = enabled }
    DisposableEffect(dispatcher) { onDispose { dispatcher.dispose() } }
    val owner = remember(dispatcher) { ChildDispatcherOwner(dispatcher) }
    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content = { content() })
}

private class ChildDispatcherOwner(override val navigationEventDispatcher: NavigationEventDispatcher) : NavigationEventDispatcherOwner
