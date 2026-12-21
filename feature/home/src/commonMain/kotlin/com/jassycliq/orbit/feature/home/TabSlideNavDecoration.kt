@file:OptIn(ExperimentalSharedTransitionApi::class, InternalCircuitApi::class)

package com.jassycliq.orbit.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.LocalNavigationGesture
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.slack.circuit.foundation.NavDecoration
import com.slack.circuit.foundation.animation.AnimatedNavEvent
import com.slack.circuit.foundation.animation.determineAnimatedNavEvent
import com.slack.circuit.foundation.internal.PredictiveBackEventHandler
import com.slack.circuit.runtime.InternalCircuitApi
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.navigation.NavArgument
import com.slack.circuit.runtime.navigation.NavStackList
import com.slack.circuit.runtime.navigation.navStackListOf
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Apollo's full-width pans for a tab's stack: the top screen slides in over a dimmed one, swipe right
 * anywhere to go back and left to go forward to the screen you just swiped away from. System back and
 * predictive back drive the same slide (and drop forward history, like `pop()`).
 *
 * Built on [AnimatedContent] with a [SeekableTransitionState], the way Circuit's own decorations are, so
 * each screen gets a real `Navigation` scope and shared elements (titles, media) fly between screens. A
 * swipe seeks the transition to the finger's fraction with [OrbitMotion.seekLinked] specs (screens and
 * flights stay under the finger); a tap or release animates it on springs. CircuitX's
 * `SlideOverNavDecoration` hosted every screen in one `SubcomposeLayout` instead, and shared elements
 * measured their end points wrong there.
 *
 * [swipeEnabled] pauses the swipe (not system back), e.g. while the keyboard is up.
 */
internal class TabSlideNavDecoration(private val swipeEnabled: @Composable () -> Boolean) : NavDecoration {

    @Composable
    override fun <T : NavArgument> DecoratedContent(
        args: NavStackList<T>,
        navigator: Navigator,
        modifier: Modifier,
        content: @Composable (T) -> Unit,
    ) {
        val current = remember(args) { SlideState(args) }
        val previous = remember(args) { args.backward()?.let(::SlideState) }
        val next = remember(args) { args.forward()?.let(::SlideState) }
        val seekable = remember { SeekableTransitionState(current) }
        val gesture = remember { mutableStateOf(false) }
        val drag = remember { DragProgress() }
        val settle = OrbitMotion.screenSlide<Float>()
        val scope = rememberCoroutineScope()

        // A tap, or the navigator call that ends a swipe: run (or finish) the slide to the new screen.
        LaunchedEffect(current) {
            if (gesture.value) seekable.animateTo(current, settle) else seekable.animateTo(current)
            gesture.value = false
            drag.reset()
        }
        // The finger's fraction, toward the screen behind (or ahead).
        LaunchedEffect(previous, next) {
            snapshotFlow { drag.fraction to drag.towardBack }.collect { (fraction, back) ->
                val target = if (back) previous else next
                if (fraction != 0f && target != null) seekable.seekTo(fraction, target)
            }
        }

        val enabled = swipeEnabled()
        val minFling = MinFlingVelocity
        val currentNavigator by rememberUpdatedState(navigator)
        val swipe = Modifier.pointerInput(enabled, previous, next) {
            if (!enabled || (previous == null && next == null)) return@pointerInput
            val minFlingPx = minFling.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val velocity = VelocityTracker().apply { addPointerInputChange(down) }
                val claim = awaitHorizontalSlop(down.id, canBack = previous != null, canForward = next != null) ?: return@awaitEachGesture
                velocity.addPointerInputChange(claim.change)
                val width = size.width.toFloat().coerceAtLeast(1f)
                val back = claim.towardBack
                var offset = claim.dx
                gesture.value = true
                drag.towardBack = back
                drag.fraction = progressOf(offset, width, back)
                horizontalDrag(claim.change.id) { change ->
                    offset += change.positionChange().x
                    velocity.addPointerInputChange(change)
                    change.consume()
                    drag.fraction = progressOf(offset, width, back)
                }
                val vx = velocity.calculateVelocity().x
                val fling = if (back) vx >= minFlingPx else vx <= -minFlingPx
                val flingAway = if (back) vx <= -minFlingPx else vx >= minFlingPx
                val commit = drag.fraction > 0f && (fling || (!flingAway && drag.fraction >= CommitFraction))
                // Clear the drag before navigating, or the new stack's seek would pick it up and slide
                // one screen further.
                if (commit) drag.reset()
                when {
                    commit && back -> currentNavigator.backward()
                    commit -> currentNavigator.forward()
                    else -> scope.launch {
                        seekable.animateTo(current, settle)
                        gesture.value = false
                        drag.reset()
                    }
                }
            }
        }

        PredictiveBackEventHandler(
            isEnabled = previous != null,
            onBackProgress = { progress, _ ->
                gesture.value = true
                if (progress != 0f && previous != null) seekable.seekTo(abs(progress), previous)
            },
            onBackCancelled = {
                seekable.animateTo(current, settle)
                gesture.value = false
            },
            onBackCompleted = { currentNavigator.pop() },
        )

        val transition = rememberTransition(seekable, label = "TabSlideNavDecoration") // not-ui-text: animation label
        var width by remember { mutableFloatStateOf(0f) }
        // A finger on this stack's slide, or on whatever opens over it (a back swipe on the media viewer):
        // flights in here follow either.
        val outerGesture = LocalNavigationGesture.current
        val anyGesture = remember(outerGesture) { derivedStateOf { gesture.value || outerGesture.value } }
        CompositionLocalProvider(LocalNavigationGesture provides anyGesture) {
            Box(modifier.fillMaxSize().onSizeChanged { width = it.width.toFloat() }.then(swipe)) {
                transition.AnimatedContent(
                    transitionSpec = { slide(if (gesture.value) OrbitMotion.seekLinked() else OrbitMotion.screenSlide()) },
                    contentKey = { it.args.active.key },
                ) { state ->
                    val backward = isBackward(transition.currentState, transition.targetState)
                    val slide = this
                    val screen = Modifier.fillMaxSize().coveredScrim(slide, backward, settled = { transition.isSettled })
                    ProvideAnimatedTransitionScope(
                        Navigation,
                        slide,
                        content = { Box(screen, content = { content(state.args.active) }) },
                    )
                }
            }
        }
    }
}

/** One stack position; equal when the same screens are back, on top and ahead (keys, not instances). */
private class SlideState<T : NavArgument>(val args: NavStackList<T>) {
    private val keys = Triple(args.backwardItems.map { it.key }, args.active.key, args.forwardItems.map { it.key })

    override fun equals(other: Any?): Boolean = other is SlideState<*> && other.keys == keys

    override fun hashCode(): Int = keys.hashCode()
}

/** Where a drag is: how far toward the screen behind ([towardBack]) or ahead, as a fraction of the width. */
private class DragProgress {
    var fraction by mutableFloatStateOf(0f)
    var towardBack by mutableStateOf(true)

    fun reset() {
        fraction = 0f
    }
}

/** A drag claimed past the touch slop; [dx] is how far it has moved so far, slop included. */
private class Claim(val change: PointerInputChange, val towardBack: Boolean, val dx: Float)

private fun progressOf(offset: Float, width: Float, back: Boolean): Float =
    ((if (back) offset else -offset) / width).coerceIn(0f, 1f)

/** The stack as it is after `backward()`: the active screen becomes the first forward one. */
private fun <T : NavArgument> NavStackList<T>.backward(): NavStackList<T>? {
    val behind = backwardItems.firstOrNull() ?: return null
    return navStackListOf(listOf(active) + forwardItems, behind, backwardItems.drop(1))
}

/** The stack as it is after `forward()`. */
private fun <T : NavArgument> NavStackList<T>.forward(): NavStackList<T>? {
    val ahead = forwardItems.firstOrNull() ?: return null
    return navStackListOf(forwardItems.drop(1), ahead, listOf(active) + backwardItems)
}

private fun isBackward(from: SlideState<*>, to: SlideState<*>): Boolean = when (determineAnimatedNavEvent(from.args, to.args)) {
    AnimatedNavEvent.Pop, AnimatedNavEvent.Backward -> true
    else -> false
}

/**
 * Forward: the new screen slides in from the trailing edge over the old one, which drifts a quarter of the
 * way back. Backward: the reverse, with the leaving screen on top. A new root crossfades.
 */
private fun <T : NavArgument> AnimatedContentTransitionScope<SlideState<T>>.slide(spec: FiniteAnimationSpec<IntOffset>): ContentTransform {
    val event = determineAnimatedNavEvent(initialState.args, targetState.args) ?: return EnterTransition.None togetherWith ExitTransition.None
    val fade = OrbitMotion.seekLinked<Float>()
    return when (event) {
        AnimatedNavEvent.Pop, AnimatedNavEvent.Backward ->
            (slideInHorizontally(spec) { -it / PARALLAX } togetherWith slideOutHorizontally(spec) { it }).apply { targetContentZIndex = -1f }
        AnimatedNavEvent.RootReset -> fadeIn(fade) togetherWith fadeOut(fade)
        else -> (slideInHorizontally(spec) { it } togetherWith slideOutHorizontally(spec) { -it / PARALLAX }).apply { targetContentZIndex = 1f }
    }
}

/**
 * Dims the screen underneath a slide, more the more of it is covered. Only while the slide is under way:
 * once the stack's transition has [settled], whatever screen is showing is drawn as is, so a scrim can't
 * outlive its slide (a tab root once stayed dimmed after coming back to it).
 */
@Composable
private fun Modifier.coveredScrim(scope: AnimatedVisibilityScope, backward: Boolean, settled: () -> Boolean): Modifier {
    val color = MaterialTheme.colorScheme.scrim
    val spec = OrbitMotion.seekLinked<Float>()
    // Underneath: the screen being covered going forward, the one being revealed going back.
    val dim by scope.transition.animateFloat(
        transitionSpec = { spec },
        label = "scrim", // not-ui-text: animation label
        targetValueByState = { state -> if (state == EnterExitState.Visible) 0f else if (backward == (state == EnterExitState.PreEnter)) SCRIM_ALPHA else 0f },
    )
    return drawWithContent {
        drawContent()
        if (dim > 0f && !settled()) drawRect(color, alpha = dim)
    }
}

/** At rest on one stack position: not seeking under a finger and not animating toward another position. */
private val Transition<*>.isSettled: Boolean
    get() = !isSeeking && !isRunning && currentState == targetState

/**
 * Waits for the drag to cross the touch slop and claims it only if it's mostly horizontal and its
 * direction has somewhere to go, so a vertical scroll, a row's swipe actions or a pager keep their drag.
 */
private suspend fun AwaitPointerEventScope.awaitHorizontalSlop(pointer: PointerId, canBack: Boolean, canForward: Boolean): Claim? {
    val slop = viewConfiguration.touchSlop
    var dx = 0f
    var dy = 0f
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == pointer } ?: return null
        if (change.isConsumed || change.changedToUpIgnoreConsumed()) return null
        dx += change.positionChange().x
        dy += change.positionChange().y
        if (abs(dy) > slop) return null
        if (abs(dx) > slop) {
            val back = dx > 0f
            if (back && !canBack || !back && !canForward) return null
            change.consume()
            return Claim(change, back, dx)
        }
    }
}

private const val PARALLAX = 4
private const val SCRIM_ALPHA = 0.32f
private const val CommitFraction = 0.5f
private val MinFlingVelocity: Dp = 125.dp
