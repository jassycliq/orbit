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
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.createChildTransition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.unit.IntSize
import com.jassycliq.orbit.core.designsystem.components.LocalNavigationGesture
import com.jassycliq.orbit.core.designsystem.components.OverlayUnderlay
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
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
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
 * The viewer gets a `Navigation` scope from this decoration's own transition; the screen underneath gets
 * an [OverlayUnderlay] scope on the same transition, so the tapped thumbnail and the viewer's image are
 * one shared element. Back (and Android's predictive back) seeks that transition, so a back swipe scrubs
 * the flight under the finger instead of shrinking the viewer into a card first.
 *
 * An overlay at the root (a viewer opened from a link) has nothing to open over, so [base] shows it as a
 * screen.
 */
internal class OverlayNavDecoration(private val base: NavDecoration) : NavDecoration {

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
        val seekable = remember { SeekableTransitionState(current) }
        val gesture = remember { mutableStateOf(false) }
        val settle = OrbitMotion.defaultSpatial<Float>()
        val fades = OverlayFades(OrbitMotion.defaultEffects(), OrbitMotion.fastEffects())

        // Opening, closing, or finishing a back swipe: run the overlay to the navigator's state.
        LaunchedEffect(current) {
            if (gesture.value) seekable.animateTo(current, settle) else seekable.animateTo(current)
            gesture.value = false
        }

        val transition = rememberTransition(seekable, label = "MediaOverlay") // not-ui-text: animation label
        val covered = transition.createChildTransition(
            label = "MediaOverlayCover", // not-ui-text: animation label
            transformToChildState = { state -> if (state.record == null) EnterExitState.Visible else EnterExitState.PostExit },
        )
        val currentNavigator by rememberUpdatedState(navigator)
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
                // wins; the overlay's own handlers (the viewer's comments sheet) are composed later and go first.
                PredictiveBackEventHandler(
                    isEnabled = overlay != null,
                    onBackProgress = { progress, _ ->
                        if (progress != 0f) {
                            gesture.value = true
                            seekable.seekTo(abs(progress), closed)
                        }
                    },
                    onBackCancelled = {
                        seekable.animateTo(current, settle)
                        gesture.value = false
                    },
                    onBackCompleted = { currentNavigator.pop() },
                )
                // Once the overlay is off the stack, its flight home is just drawing: touches go through it to
                // the screen it lands on (a swipe on Home mid-flight), not to the viewer that's leaving.
                val popped = overlay == null
                transition.AnimatedContent(
                    modifier = Modifier.fillMaxSize().then(if (popped) Modifier.passTouchesBelow() else Modifier),
                    transitionSpec = { overlay(if (gesture.value) OverlayFades.Linked else fades) },
                    contentKey = { it.record?.key },
                ) { state ->
                    val record = state.record
                    if (record != null) {
                        val overlay = this
                        Box(propagateMinConstraints = true) {
                            ProvideAnimatedTransitionScope(Navigation, overlay, content = { content(record) })
                            if (popped && overlay.transition.targetState != EnterExitState.Visible) TouchCover(Modifier.matchParentSize())
                        }
                    }
                }
            }
        }
    }
}

/** Lets touches on this layout go on to the sibling drawn under it (the screen under the overlay). */
private fun Modifier.passTouchesBelow(): Modifier = then(TouchCatcherElement(shareWithSiblings = true))

/** Keeps touches off what it's drawn over (the leaving overlay's content) without consuming them. Draws nothing. */
@Composable
private fun TouchCover(modifier: Modifier) {
    Box(modifier.then(TouchCatcherElement(shareWithSiblings = false)))
}

/** A hit-test participant that does nothing with the touch, optionally letting it on to the sibling below. */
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

/** While [off], back handlers and key commands composed in [content] don't take anything. */
@Composable
private fun WithoutBackOrKeys(off: Boolean, content: @Composable () -> Unit) {
    BackHandlersEnabled(!off, content = { KeyCommandsEnabled(!off, content = content) })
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
