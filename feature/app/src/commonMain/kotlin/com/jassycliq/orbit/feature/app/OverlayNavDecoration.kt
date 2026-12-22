@file:OptIn(InternalCircuitApi::class, ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.feature.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.createChildTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.unit.IntSize
import com.jassycliq.orbit.core.designsystem.components.LocalNavigationGesture
import com.jassycliq.orbit.core.designsystem.components.MediaFlight
import com.jassycliq.orbit.core.designsystem.components.MediaFlightHost
import com.jassycliq.orbit.core.designsystem.components.OverlayUnderlay
import com.jassycliq.orbit.core.designsystem.components.rememberInterruptibleTransition
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.keyboard.KeyCommandsEnabled
import com.jassycliq.orbit.core.navigation.BackHandlersEnabled
import com.jassycliq.orbit.core.navigation.OverlayScreen
import com.slack.circuit.foundation.NavDecoration
import com.slack.circuit.foundation.internal.PredictiveBackEventHandler
import com.slack.circuit.runtime.InternalCircuitApi
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.navigation.NavArgument
import com.slack.circuit.runtime.navigation.NavStackList
import com.slack.circuit.runtime.navigation.navStackListOf
import kotlin.math.abs

/**
 * Opens an [OverlayScreen] (the media viewer) over the screen it came from, the way Apollo does, instead of
 * pushing it like a screen: the stack underneath is handed to [base] without it, so it never leaves
 * composition.
 * Closing is then a single motion: the media flies home from wherever it is (a drag-down, the close
 * button, a back swipe) while the backdrop fades, with the screen already there to land on. Before, the
 * screen below had to come back first, so a drag-down showed an empty window behind the media and the
 * flight only began once the screen had been rebuilt.
 *
 * The viewer gets a `Navigation` scope from this decoration's own transition and a [MediaFlight] on it; the
 * screen underneath gets an [OverlayUnderlay] scope on the same transition, so the tapped thumbnail and the
 * viewer's image are one shared element. Back (and Android's predictive back) seeks that transition, so a back swipe scrubs
 * the flight under the finger instead of shrinking the viewer into a card first.
 *
 * An overlay at the root (a viewer opened from a link) has nothing to open over, so [base] shows it as a
 * screen.
 */
class OverlayNavDecoration(private val base: NavDecoration) : NavDecoration {

    @Composable
    override fun <T : NavArgument> DecoratedContent(
        args: NavStackList<T>,
        navigator: Navigator,
        modifier: Modifier,
        content: @Composable (T) -> Unit,
    ) {
        val behind = args.backwardItems.firstOrNull()
        val overlay = args.active.takeIf { it.screen is OverlayScreen && behind != null }
        val stack = if (overlay != null && behind != null) navStackListOf(args.forwardItems.toList(), behind, args.backwardItems.drop(1)) else args
        val current = remember(overlay) { OverlayState(overlay) }
        val closed = remember { OverlayState<T>(null) }
        val fades = OverlayFades(OrbitMotion.defaultEffects(), OrbitMotion.fastEffects())
        // Opening, closing, following a back swipe: one transition, which a dismiss can turn around half way in.
        val motion = rememberInterruptibleTransition(current, label = "MediaOverlay", settle = OrbitMotion.defaultSpatial()) // not-ui-text: animation label
        val transition = motion.transition
        val gesture = motion.gesture
        val covered = transition.createChildTransition(
            label = "MediaOverlayCover", // not-ui-text: animation label
            transformToChildState = { state -> if (state.record == null) EnterExitState.Visible else EnterExitState.PostExit },
        )
        val currentNavigator by rememberUpdatedState(navigator)
        // The open overlay's flight, for the back gesture; one that's still landing has its own.
        val open = remember { OpenFlight() }
        CompositionLocalProvider(LocalNavigationGesture provides gesture) {
            Box(modifier.fillMaxSize()) {
                // The overlay owns back and the keyboard for as long as it's on the stack (opening, open, under a
                // back swipe): the screen underneath gets neither, even from a handler it registers after the
                // overlay's or one that sits deeper (a tab's screens).
                OverlayUnderlay(
                    covered,
                    content = { WithoutBackOrKeys(overlay != null, content = { base.DecoratedContent(stack, navigator, Modifier.fillMaxSize(), content) }) },
                )
                // The stack underneath has its back handlers off while an overlay is up (above), so this one
                // wins; the overlay's own handlers (a sheet it opened) are composed later and go first.
                PredictiveBackEventHandler(
                    isEnabled = overlay != null,
                    // Neither waits: the transition follows the finger on its own, so the pop is never held up.
                    onBackProgress = { progress, _ ->
                        open.flight?.swipeBack(abs(progress))
                        motion.seekTo(abs(progress), closed)
                    },
                    onBackCancelled = {
                        open.flight?.swipeBack(null)
                        motion.release()
                    },
                    onBackCompleted = { open.flight?.close { currentNavigator.pop() } ?: currentNavigator.pop() },
                )
                // Once the overlay is off the stack, its flight home is just drawing: touches go through it to
                // the screen it lands on (a swipe on Home mid-flight), not to the viewer that's leaving. The two
                // touch layers stay for good and only change what they let through: Compose hangs everything a
                // finger hit off one chain, so a layer that left with the viewer would take the gesture on the
                // screen underneath with it.
                val popped = overlay == null
                Box(Modifier.fillMaxSize().touchLayer(sharesBelow = popped)) {
                    transition.AnimatedContent(
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = { overlay(if (gesture.value) OverlayFades.Linked else fades) },
                        contentKey = { it.record?.key },
                    ) { state ->
                        val record = state.record
                        if (record != null) {
                            MediaFlightHost(
                                isOnStack = overlay?.key == record.key,
                                // The stack itself: a pop shows there at once, in composition a frame later.
                                isOnTop = { currentNavigator.peek() == record.screen },
                                onFlight = { open.flight = it },
                                content = { content(record) },
                            )
                        }
                    }
                    Box(Modifier.matchParentSize().touchLayer(sharesBelow = !popped))
                }
            }
        }
    }
}

/**
 * Takes part in hit testing without doing anything with the touch or drawing. [sharesBelow] lets touches go on to the
 * siblings drawn under this layout; without it they stop here.
 */
private fun Modifier.touchLayer(sharesBelow: Boolean): Modifier = then(TouchLayerElement(sharesBelow))

private data class TouchLayerElement(val sharesBelow: Boolean) : ModifierNodeElement<TouchLayerNode>() {
    override fun create() = TouchLayerNode(sharesBelow)

    override fun update(node: TouchLayerNode) {
        node.sharesBelow = sharesBelow
    }
}

private class TouchLayerNode(var sharesBelow: Boolean) : Modifier.Node(), PointerInputModifierNode {
    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) = Unit

    override fun onCancelPointerInput() = Unit

    override fun sharePointerInputWithSiblings(): Boolean = sharesBelow
}

/** While [off], back handlers and key commands composed in [content] don't take anything. */
@Composable
private fun WithoutBackOrKeys(off: Boolean, content: @Composable () -> Unit) {
    BackHandlersEnabled(!off, content = { KeyCommandsEnabled(!off, content = content) })
}

private class OpenFlight {
    var flight: MediaFlight? = null
}

/** The overlay on top, or null; equal when it's the same record. */
private class OverlayState<T : NavArgument>(val record: T?) {
    override fun equals(other: Any?): Boolean = other is OverlayState<*> && other.record?.key == record?.key

    override fun hashCode(): Int = record?.key.hashCode()
}

/** How the overlay fades in and out; under a finger both follow the swipe ([Linked]). */
private class OverlayFades(val fadeIn: FiniteAnimationSpec<Float>, val fadeOut: FiniteAnimationSpec<Float>) {
    companion object {
        val Linked = OverlayFades(OrbitMotion.seekLinked(), OrbitMotion.seekLinked())
    }
}

/**
 * The overlay (the viewer's black backdrop) fades in as its media flies out of the thumbnail, and fades out
 * (faster) as the media flies back.
 */
private fun <T : NavArgument> AnimatedContentTransitionScope<OverlayState<T>>.overlay(fades: OverlayFades): ContentTransform = when {
    initialState.record == null -> fadeIn(fades.fadeIn) togetherWith ExitTransition.None
    targetState.record == null -> EnterTransition.None togetherWith fadeOut(fades.fadeOut)
    else -> fadeIn(fades.fadeIn) togetherWith fadeOut(fades.fadeOut)
}.using(null) // The overlay always fills the window; nothing to resize.
