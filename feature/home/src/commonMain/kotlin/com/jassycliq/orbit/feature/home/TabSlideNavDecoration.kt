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
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import com.jassycliq.orbit.core.designsystem.components.FoldMotion
import com.jassycliq.orbit.core.designsystem.components.foldListBeside
import com.jassycliq.orbit.core.designsystem.components.foldPage
import com.jassycliq.orbit.core.navigation.LocalCarriedState
import com.jassycliq.orbit.core.navigation.LocalOpenDetail
import com.jassycliq.orbit.core.navigation.OpenDetails
import com.jassycliq.orbit.core.navigation.PaneDetailScreen
import com.jassycliq.orbit.core.navigation.PaneListScreen
import com.jassycliq.orbit.core.designsystem.components.InterruptibleTransition
import com.jassycliq.orbit.core.designsystem.components.LocalNavigationGesture
import com.jassycliq.orbit.core.designsystem.components.NoSharedElements
import com.jassycliq.orbit.core.designsystem.components.rememberInterruptibleTransition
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

/**
 * Apollo's full-width pans for a tab's stack: the top screen slides in over a dimmed one, swipe right
 * anywhere to go back and left to go forward to the screen you just swiped away from. System back and
 * predictive back drive the same slide (and drop forward history, like `pop()`).
 *
 * Built on [AnimatedContent] with an [InterruptibleTransition], the way Circuit's own decorations are, so
 * each screen gets a real `Navigation` scope and shared elements (titles, media) fly between screens. A
 * swipe seeks the transition to the finger's fraction with [OrbitMotion.seekLinked] specs (screens and
 * flights stay under the finger); a tap or release animates it on springs. CircuitX's
 * `SlideOverNavDecoration` hosted every screen in one `SubcomposeLayout` instead, and shared elements
 * measured their end points wrong there.
 *
 * [rootKey] is the key of the tab's root. Back goes toward it: system back is off on the root itself, and on a page
 * to its left ([TabStack]'s side page) it slides forward to the root.
 *
 * [arrangement] changes when the screens were moved between pages and panes for another window size: the stack is then
 * just as it is, without a slide, and [fold] draws the way there. [details] go with their screens.
 *
 * [swipeEnabled] pauses the swipe (not system back), e.g. while the keyboard is up.
 */
internal class TabSlideNavDecoration(
    private val rootKey: () -> String?,
    private val arrangement: () -> Int,
    private val fold: FoldMotion,
    private val details: OpenDetails,
    private val swipeEnabled: @Composable () -> Boolean,
) : NavDecoration {

    @Composable
    override fun <T : NavArgument> DecoratedContent(
        args: NavStackList<T>,
        navigator: Navigator,
        modifier: Modifier,
        content: @Composable (T) -> Unit,
    ) {
        key(
            arrangement(),
            block = {
                Stack(
                    args,
                    navigator,
                    modifier,
                    content = { shown -> CompositionLocalProvider(*openDetailOf(shown), content = { content(shown) }) },
                )
            },
        )
    }

    /** The screen's place for what it opens beside itself, or for what it takes along into the pane. */
    private fun openDetailOf(shown: NavArgument): Array<ProvidedValue<*>> = arrayOf(
        LocalOpenDetail provides if (shown.screen is PaneListScreen) details.beside(shown.key) else null,
        LocalCarriedState provides if (shown.screen is PaneDetailScreen) details.page(shown.key) else null,
    )

    @Composable
    private fun <T : NavArgument> Stack(args: NavStackList<T>, navigator: Navigator, modifier: Modifier, content: @Composable (T) -> Unit) {
        val current = remember(args) { SlideState(args) }
        val previous = remember(args) { args.backward()?.let(::SlideState) }
        val next = remember(args) { args.forward()?.let(::SlideState) }
        // A tap, a swipe or system back: one slide, which can be turned around half way.
        val motion = rememberInterruptibleTransition(current, label = "TabSlideNavDecoration", settle = OrbitMotion.screenSlide()) // not-ui-text: animation label
        val transition = motion.transition
        val gesture = motion.gesture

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
                val target = (if (back) previous else next) ?: return@awaitEachGesture
                var offset = claim.dx
                motion.seekTo(progressOf(offset, width, back), target)
                horizontalDrag(claim.change.id) { change ->
                    offset += change.positionChange().x
                    velocity.addPointerInputChange(change)
                    change.consume()
                    motion.seekTo(progressOf(offset, width, back), target)
                }
                val vx = velocity.calculateVelocity().x
                val fling = if (back) vx >= minFlingPx else vx <= -minFlingPx
                val flingAway = if (back) vx <= -minFlingPx else vx >= minFlingPx
                val fraction = progressOf(offset, width, back)
                val commit = fraction > 0f && (fling || (!flingAway && fraction >= CommitFraction))
                when {
                    commit && back -> currentNavigator.backward()
                    commit -> currentNavigator.forward()
                    else -> motion.release()
                }
            }
        }

        // Where system back goes, which isn't always where a back swipe does (see rootKey).
        val backTarget = if (args.active.key == rootKey()) null else previous ?: next
        PredictiveBackEventHandler(
            isEnabled = backTarget != null,
            onBackProgress = { progress, _ -> if (backTarget != null) motion.seekTo(abs(progress), backTarget) },
            onBackCancelled = { motion.release() },
            onBackCompleted = { currentNavigator.pop() },
        )

        var width by remember { mutableFloatStateOf(0f) }
        // A finger on this stack's slide, or on whatever opens over it (a back swipe on the media viewer):
        // flights in here follow either.
        val outerGesture = LocalNavigationGesture.current
        val anyGesture = remember(outerGesture) { derivedStateOf { gesture.value || outerGesture.value } }
        CompositionLocalProvider(LocalNavigationGesture provides anyGesture) {
            Box(modifier.fillMaxSize().onSizeChanged { width = it.width.toFloat() }.then(swipe)) {
                // Folding: the list the page was beside slides off with it. It gives way to a slide or a swipe, which
                // shows the same list.
                val list = args.backwardItems.firstOrNull()
                val listLeaves by remember(args) { derivedStateOf { fold.showsListBeside(args.active.key) && !gesture.value && transition.targetState == current } }
                if (list != null && listLeaves) {
                    // Its elements stay put: the page it opened has the same ones, and both are here to stay.
                    NoSharedElements(content = { Box(Modifier.fillMaxSize().foldListBeside(fold, args.active.key), content = { content(list) }) })
                }
                transition.AnimatedContent(
                    modifier = Modifier.foldPage(fold, args.active.key),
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
