package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.unit.IntSize

/**
 * Wraps one screen of a nav decoration (the app stack's, a tab's slide, the media overlay). Once [scope]'s
 * screen is on its way out (popped, covered by a push, or under a predictive back or slide drag), touches and
 * focused keys stop reaching it, so a quick tap or swipe during the exit can't act on a screen that is leaving
 * (Jose saw a swipe up open the media viewer's comments while it closed).
 *
 * The touches aren't swallowed, though: they still reach the decoration around the screen, so a back swipe
 * started while a screen or its media is still settling takes over the transition instead of being ignored.
 * A decoration that draws the leaving screen over the one it returns to (the media overlay closing) also
 * passes them down with [shareInputWithScreenBelow].
 *
 * Every decoration applies it to every screen; a screen that animates itself out before it pops (the media
 * viewer's fly-off) adds an [InputBlocker] for that stretch.
 */
@Composable
fun LeavingScreenGuard(scope: AnimatedVisibilityScope, content: @Composable () -> Unit) {
    val leaving = scope.transition.targetState != EnterExitState.Visible
    Box(Modifier.onPreviewKeyEvent { leaving }, propagateMinConstraints = true) {
        content()
        if (leaving) InputBlocker(Modifier.matchParentSize())
    }
}

/**
 * Keeps touches that land on it from whatever it's drawn over (size it over what it guards), without consuming
 * them: its ancestors (a nav decoration's swipe) still get each touch unconsumed. Draws nothing.
 */
@Composable
fun InputBlocker(modifier: Modifier = Modifier) {
    Box(modifier.then(TouchCatcherElement(shareWithSiblings = false)))
}

/**
 * While [enabled], touches on this layout also go on to the sibling drawn under it. For a decoration whose
 * leaving screen is drawn over the screen it returns to (the media overlay flying home): with the
 * [LeavingScreenGuard] stopping the leaving screen itself, the screen underneath takes the touch, so a back
 * swipe or a tap there works mid-flight. Leave it off while the top screen should cover the one below.
 */
fun Modifier.shareInputWithScreenBelow(enabled: Boolean): Modifier = if (enabled) then(TouchCatcherElement(shareWithSiblings = true)) else this

/**
 * Takes part in hit testing (so siblings under it don't get the touch, unless [shareWithSiblings]) and does
 * nothing with the touch.
 */
private data class TouchCatcherElement(val shareWithSiblings: Boolean) : ModifierNodeElement<TouchCatcherNode>() {
    override fun create() = TouchCatcherNode(shareWithSiblings)

    override fun update(node: TouchCatcherNode) {
        node.shareWithSiblings = shareWithSiblings
    }
}

private class TouchCatcherNode(var shareWithSiblings: Boolean) : Modifier.Node(), PointerInputModifierNode {
    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) = Unit

    override fun onCancelPointerInput() = Unit

    override fun sharePointerInputWithSiblings(): Boolean = shareWithSiblings
}
