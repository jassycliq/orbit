@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.scaleToBounds
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionLayout // ds-wrapper
import com.slack.circuit.sharedelements.SharedElementTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation

/*
 * Orbit's shared element transitions (design/MOTION_AUDIT.md, M27 onward).
 *
 * One SharedElementTransitionLayout wraps the nav host, so every screen push gets Circuit's `Navigation`
 * animated scope (predictive back scrubs the flight). List-detail layouts add a second scope for their
 * detail pane ([DetailPaneContent]), because a pane swaps posts without any navigator push. Feature code
 * only calls the modifiers below; they pick the right scope and do nothing where there is none (tests,
 * previews), so the same code runs on phones, foldables and tablets.
 */

/**
 * The app's one shared element host (around the nav host). Elements only fly inside the window it's in:
 * content that Compose draws in a window of its own (a bottom sheet, a dialog, a popup) still sees the host
 * through composition locals, but its layouts aren't part of the host's hierarchy, and a match there throws
 * "layouts are not part of the same hierarchy" mid-frame (the media viewer's comments sheet running the post
 * screen over an open post). [currentSharedScope] compares windows, and [NoSharedElements] marks the
 * designsystem's sheets and dialogs too, for platforms whose popups share a window object.
 *
 * Flights draw above everything in the host, bars included, so each one is clipped the way its ends are
 * (FlightClip.kt): media flying home to a row cut off by the bottom bar slides under the bar.
 */
@Composable
fun OrbitSharedElementLayout(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val ends = remember { FlightEnds() }
    CompositionLocalProvider(
        LocalSharedElementWindow provides LocalWindowInfo.current,
        LocalFlightEnds provides ends,
        content = { SharedElementTransitionLayout(modifier, content = { content() }) },
    )
}

/** [content] draws outside the shared element host's layout (a sheet, a dialog): its elements never fly. */
@Composable
fun NoSharedElements(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSharedElementsAllowed provides false, content = content)
}

private val LocalSharedElementWindow = staticCompositionLocalOf<WindowInfo?> { null }
private val LocalSharedElementsAllowed = staticCompositionLocalOf { true }

/** The animated scope of a list-detail layout's detail pane: each new selection enters it, the old one leaves. */
data object DetailPaneScope : SharedElementTransitionScope.AnimatedScope

/**
 * The navigation scope of the stack that hosts a nested one (the app stack around a tab's stack). A screen
 * pushed on the outer stack (the media viewer over a tab) animates in this scope, not the tab's.
 */
data object OuterNavigationScope : SharedElementTransitionScope.AnimatedScope

/**
 * The scope of a screen that stays on screen under an overlay (the media viewer opens over the screen it
 * came from instead of replacing it): Visible while nothing covers it, PostExit while the overlay is up.
 * Its elements fly into the overlay and back home without the screen ever leaving composition.
 */
data object OverlayCoverScope : SharedElementTransitionScope.AnimatedScope

/**
 * Content an overlay opens over (see [OverlayCoverScope]). [covered] runs PostExit while the overlay comes
 * up and back to Visible while it goes away; the content itself never moves or fades, only its shared
 * elements fly. An element whose twin is in the overlay hides while covered, so a drag that shows the
 * screen through the overlay never shows the same image twice.
 */
@Composable
fun OverlayUnderlay(covered: Transition<EnterExitState>, content: @Composable () -> Unit) {
    val scope = remember(covered) { CoverScope(covered) }
    ProvideAnimatedTransitionScope(OverlayCoverScope, scope, content = { content() })
}

private class CoverScope(override val transition: Transition<EnterExitState>) : AnimatedVisibilityScope

/**
 * Wrap a nested NavigableCircuitContent (per-tab back stacks) in this, so elements inside it still fly to
 * screens pushed on the outer stack.
 */
@Composable
fun NestedNavigation(content: @Composable () -> Unit) {
    val outer = currentSharedScope()?.findAnimatedScope(Navigation)
    if (outer == null) content() else ProvideAnimatedTransitionScope(OuterNavigationScope, outer, content = { content() })
}

/**
 * Which element is the one the user tapped, for keys that several elements on a screen carry at once
 * (every post in r/pics shows "r/pics"). Claim the key in the click handler, before navigating; only the
 * claimed element takes part in the flight there and back. One lives as long as the nav host that provides
 * it in [LocalSharedElementSources]; read it with `LocalSharedElementSources.current`.
 */
@Stable
class SharedElementSources {
    private val claimed = mutableStateMapOf<Any, Any>()

    fun claim(key: Any, source: Any) {
        claimed[key] = source
    }

    internal fun isClaimed(key: Any, source: Any): Boolean = claimed[key] == source
}

/**
 * True while a finger (a swipe, predictive back) drives the navigation transition rather than time. The
 * nav decoration that runs the gesture provides it; flights then use [OrbitMotion.seekLinked] so they stay
 * under the finger along with the screens.
 */
val LocalNavigationGesture = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(false) }

/** The nav host's [SharedElementSources]. Without a nav host (tests, previews) each read gets an empty one. */
val LocalSharedElementSources = staticCompositionLocalOf { SharedElementSources() }

/**
 * True while this screen is being pushed or popped (including a predictive back drag), so the media viewer can
 * show its flying image instead of the pager. Known from the first frame, unlike the flight itself.
 */
val isScreenTransitionRunning: Boolean
    @Composable get() {
        val transition = currentSharedScope()?.navigationScope()?.transition ?: return false
        return !transition.isSettled
    }

/**
 * This element (an image, an icon, a container) is the same object as the element with [key] on the
 * screen or pane being opened or closed, and flies there. [shape] is how its parent clips it at rest: the
 * flight's corners go from one end's shape to the other's on the way; null leaves it unclipped (text that keeps its own size while it moves). With a [source], it flies only if it's the one claimed in [LocalSharedElementSources].
 */
@Composable
fun Modifier.orbitSharedElement(key: Any, shape: Shape? = RectangleShape, source: Any? = null): Modifier {
    val shared = currentSharedScope() ?: return this
    if (source != null && !LocalSharedElementSources.current.isClaimed(key, source)) return this
    if (shared.leavingUnderOverlay()) return this
    val animated = shared.activeScope() ?: return this
    val bounds = orbitBoundsTransform()
    val end = rememberFlightEnd(key, shape)
    return with(shared) {
        val state = rememberSharedContentState(key)
        this@orbitSharedElement
            .flightEnd(shared, end)
            .sharedElement(
                sharedContentState = state,
                animatedVisibilityScope = animated,
                boundsTransform = bounds,
                clipInOverlayDuringTransition = flightClip(end, shape),
            )
            .hiddenWhileCovered(animated, state)
    }
}

/**
 * Text or a container whose two sides look different (a title in two type sizes, a row and a whole
 * screen): the bounds fly while the two contents crossfade, each scaled into the moving bounds so text never
 * reflows mid-flight. A [remeasure]d container instead lays its content out again at each size (a
 * container transform), for content that can't be scaled.
 */
@Composable
fun Modifier.orbitSharedBounds(
    key: Any,
    shape: Shape = RectangleShape,
    source: Any? = null,
    remeasure: Boolean = false,
): Modifier {
    val shared = currentSharedScope() ?: return this
    if (source != null && !LocalSharedElementSources.current.isClaimed(key, source)) return this
    if (shared.leavingUnderOverlay()) return this
    // Only elements that fly into an overlay take its scope: a title fading out under the media viewer would
    // stay faded while a drag shows the screen through it.
    val animated = shared.activeScope(withCover = false) ?: return this
    val bounds = orbitBoundsTransform()
    val gesture = LocalNavigationGesture.current.value
    val enter = fadeIn(if (gesture) OrbitMotion.seekLinked() else OrbitMotion.defaultEffects())
    val exit = fadeOut(if (gesture) OrbitMotion.seekLinked() else OrbitMotion.fastEffects())
    val end = rememberFlightEnd(key, shape)
    return with(shared) {
        this@orbitSharedBounds.flightEnd(shared, end).sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animated,
            enter = enter,
            exit = exit,
            boundsTransform = bounds,
            resizeMode = if (remeasure) SharedTransitionScope.ResizeMode.RemeasureToBounds else scaleToBounds(ContentScale.Fit, Alignment.CenterStart),
            clipInOverlayDuringTransition = flightClip(end, shape),
        )
    }
}

/**
 * A piece of a list row (a thumbnail) that flies to the detail it opens, on phones and in two-pane layouts.
 *
 * [detailShowsThis] is null when no detail pane is on screen: the row then shares [key] through the
 * navigation scope like any element. In a two-pane layout the row never leaves, so a copy of [content]
 * ("ghost") is drawn over the real one and carries the key: while this row's item is open in the detail
 * pane (or another screen covers the list) the ghost is hidden, which sends it flying into the pane, and
 * it flies home when the pane moves on. The row underneath stays put.
 */
@Composable
fun SharedRowElement(
    key: Any,
    detailShowsThis: Boolean?,
    modifier: Modifier = Modifier,
    shape: Shape? = RectangleShape,
    content: @Composable () -> Unit,
) {
    val shared = currentSharedScope()
    if (shared != null && shared.leavingUnderOverlay()) {
        Box(modifier, content = { content() })
        return
    }
    if (shared == null || detailShowsThis == null) {
        Box(modifier.orbitSharedElement(key, shape), content = { content() })
        return
    }
    val navigation = shared.navigationScope()?.transition
    val screenShown = navigation == null || navigation.targetState == EnterExitState.Visible
    val bounds = orbitBoundsTransform()
    val state = with(shared) { rememberSharedContentState(key) }
    val end = rememberFlightEnd(key, shape)
    // Covered by an overlay showing this row's media: the row hides its copy too (see [OverlayUnderlay]).
    val covered = navigation != null && navigation.isCovered && state.isMatchFound
    Box(modifier) {
        Box(Modifier.graphicsLayer { alpha = if (covered) 0f else 1f }, content = { content() })
        val ghost = with(shared) {
            Modifier.matchParentSize().flightEnd(shared, end).sharedElementWithCallerManagedVisibility(
                sharedContentState = state,
                visible = !detailShowsThis && screenShown,
                boundsTransform = bounds,
                clipInOverlayDuringTransition = flightClip(end, shape),
            )
        }
        Box(ghost, content = { content() })
    }
}

/**
 * The detail pane of a list-detail layout: each new [target] crossfades in and gives its content the
 * [DetailPaneScope], so the selected item's media can fly in from its row while the previous item's flies
 * home (M35–M37).
 *
 * The last [KEPT_PANES] targets keep their saveable state (scroll position, collapsed comments), so going back to one
 * finds it as it was left. [contentKey] has to be something saved state can hold: a string or a screen.
 */
@Composable
fun <T> DetailPaneContent(
    target: T,
    modifier: Modifier = Modifier,
    contentKey: (T) -> Any? = { it },
    content: @Composable (T) -> Unit,
) {
    val enter = fadeIn(OrbitMotion.defaultEffects())
    val exit = fadeOut(OrbitMotion.fastEffects())
    val kept = rememberSaveableStateHolder()
    val recent = rememberSaveable { arrayListOf<Any>() }
    val targetKey = contentKey(target) ?: NO_TARGET
    LaunchedEffect(targetKey) {
        recent -= targetKey
        recent += targetKey
        while (recent.size > KEPT_PANES) kept.removeState(recent.removeAt(0))
    }
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        transitionSpec = { (enter togetherWith exit).using(SizeTransform(clip = false)) },
        contentKey = contentKey,
        content = { shown ->
            kept.SaveableStateProvider(
                key = contentKey(shown) ?: NO_TARGET,
                content = { ProvideAnimatedTransitionScope(DetailPaneScope, this, content = { content(shown) }) },
            )
        },
    )
}

/** Few enough that their state fits the bundle Android saves the screen in. */
private const val KEPT_PANES = 20
private const val NO_TARGET = ""


@Composable
private fun orbitBoundsTransform(): BoundsTransform {
    val spec = OrbitMotion.defaultSpatial<Rect>()
    val linked = OrbitMotion.seekLinked<Rect>()
    val gesture = LocalNavigationGesture.current
    return remember(spec, linked, gesture) {
        val flight = FlightSpec(spec, linked, gesture)
        BoundsTransform { _, _ -> flight }
    }
}

/**
 * A swipe's flight follows the finger ([linked]), a tap's springs ([free]). Compose asks for a flight's spec
 * once and keeps it when the flight is turned around, so this decides on each leg: a back swipe that catches
 * media still flying open takes it under the finger.
 */
private class FlightSpec(
    private val free: FiniteAnimationSpec<Rect>,
    private val linked: FiniteAnimationSpec<Rect>,
    private val gesture: State<Boolean>,
) : FiniteAnimationSpec<Rect> {
    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<Rect, V>): VectorizedFiniteAnimationSpec<V> =
        (if (gesture.value) linked else free).vectorize(converter)
}

@Composable
internal fun currentSharedScope(): SharedElementTransitionScope? {
    if (!SharedElementTransitionScope.isAvailable || !LocalSharedElementsAllowed.current) return null
    // Another window (see OrbitSharedElementLayout): its layouts can't be measured against the host's.
    val host = LocalSharedElementWindow.current
    if (host != null && host !== LocalWindowInfo.current) return null
    var scope: SharedElementTransitionScope? = null
    SharedElementTransitionScope(content = { scope = this })
    return scope
}

/**
 * The detail pane's scope while the screen itself sits still; the screen's navigation scope while it's being
 * pushed, popped or covered, so a pane's media still flies into the media viewer and back.
 */
private fun SharedElementTransitionScope.activeScope(withCover: Boolean = true): AnimatedVisibilityScope? {
    val navigation = navigationScope(withCover)
    val pane = findAnimatedScope(DetailPaneScope) ?: return navigation
    if (navigation == null) return pane
    return if (navigation.transition.isSettled) pane else navigation
}

/**
 * An overlay's cover scope while one is up or coming and going (see [OverlayCoverScope]); else the outer
 * stack's scope while it pushes or pops (a screen over a tab), else this stack's own.
 */
internal fun SharedElementTransitionScope.navigationScope(withCover: Boolean = true): AnimatedVisibilityScope? {
    if (withCover) findAnimatedScope(OverlayCoverScope)?.takeUnless { it.transition.isSettled }?.let { return it }
    val outer = findAnimatedScope(OuterNavigationScope)
    if (outer != null && !outer.transition.isSettled) return outer
    return findAnimatedScope(Navigation) ?: outer
}

/**
 * True on a screen that started leaving while an overlay over it was up or closing: the media viewer's
 * Comments button closes the viewer and opens the post at the same moment. The overlay's media flying into
 * the post is that change's one motion, so nothing on the leaving screen flies. Its elements would otherwise
 * claim the landing too (the cover scope still shows them; Compose never settles two landings), and its
 * thumbnail would fly on into the post with the slide: the media stopped at the feed thumbnail, then moved on.
 * Decided once, when the screen starts leaving, so it holds after the overlay is gone and the slide goes on.
 */
@Composable
private fun SharedElementTransitionScope.leavingUnderOverlay(): Boolean {
    val navigation = navigationScope(withCover = false)?.transition ?: return false
    val cover = findAnimatedScope(OverlayCoverScope)?.transition ?: return false
    val leaving = navigation.targetState == EnterExitState.PostExit
    return remember(navigation, leaving) { leaving && !cover.isSettled }
}

/**
 * True once this screen has finished arriving and isn't leaving: its navigation transition (a push, the tab
 * slide, an overlay opening or closing, a back swipe) is at rest. Input keeps flowing while it's false; use it
 * for what shouldn't start mid-transition, like opening a sheet over a viewer that is still flying home.
 * True where there's no navigation scope (a sheet, a test without one).
 */
val isScreenSettled: Boolean
    @Composable get() = currentSharedScope()?.findAnimatedScope(Navigation)?.transition?.isSettled ?: true

/**
 * True from the moment this screen starts to leave (popped, or under a back swipe) until it's gone. Controls stay
 * up on the way in and go away with this, rather than waiting for [isScreenSettled]: a spring takes long after it
 * looks finished to settle.
 */
val isScreenLeaving: Boolean
    @Composable get() = currentSharedScope()?.findAnimatedScope(Navigation)?.transition?.targetState == EnterExitState.PostExit

/**
 * Draws this (an overlay's buttons) above media in flight, which otherwise covers everything on screen. It then
 * draws outside its parents, so it doesn't fade with them: give it a fade of its own.
 */
@Composable
fun Modifier.drawAboveFlights(): Modifier {
    val shared = currentSharedScope() ?: return this
    return with(shared) { this@drawAboveFlights.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f) }
}

private val Transition<EnterExitState>.isSettled: Boolean
    get() = currentState == EnterExitState.Visible && targetState == EnterExitState.Visible

/** Sitting under an overlay that's fully up (not on its way in or out). */
private val Transition<EnterExitState>.isCovered: Boolean
    get() = currentState == EnterExitState.PostExit && targetState == EnterExitState.PostExit

/**
 * Hides an element under an overlay that shows its twin. Once the overlay is up no flight is running, so
 * Compose draws both in place; the overlay's backdrop hides this one until a drag fades it.
 */
private fun Modifier.hiddenWhileCovered(scope: AnimatedVisibilityScope, state: SharedTransitionScope.SharedContentState): Modifier =
    graphicsLayer { alpha = if (scope.transition.isCovered && state.isMatchFound) 0f else 1f }
