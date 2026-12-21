package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Wraps one screen of a nav decoration (the app stack's, a tab's slide). Once [scope]'s screen is on its way
 * out (popped, covered by a push, or under a predictive back or slide drag), touches and focused keys stop
 * reaching it, so a quick tap or swipe during the exit can't act on a screen that is leaving (Jose saw a swipe
 * up open the media viewer's comments while it closed). Every decoration applies it to every screen;
 * a screen that animates itself out before it pops (the media viewer's fly-off) adds an [InputBlocker] for
 * that stretch.
 */
@Composable
fun LeavingScreenGuard(scope: AnimatedVisibilityScope, content: @Composable () -> Unit) {
    val leaving = scope.transition.targetState != EnterExitState.Visible
    Box(Modifier.onPreviewKeyEvent { leaving }, propagateMinConstraints = true) {
        content()
        if (leaving) InputBlocker(Modifier.matchParentSize())
    }
}

/** Swallows every touch that lands on it (size it over what it guards). Draws nothing. */
@Composable
fun InputBlocker(modifier: Modifier = Modifier) {
    Box(
        modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        },
    )
}
