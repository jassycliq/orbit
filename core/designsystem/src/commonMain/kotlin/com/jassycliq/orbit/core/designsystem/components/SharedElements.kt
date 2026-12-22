@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.scaleToBounds
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.navigation.OpenedItemKey
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionLayout // ds-wrapper
import com.slack.circuit.sharedelements.SharedElementTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation

/*
 * Orbit's shared element transitions (design/MOTION_AUDIT.md, M27 onward).
 *
 * One SharedElementTransitionLayout wraps the nav host, so every screen push gets Circuit's `Navigation`
 * animated scope (predictive back scrubs the flight). List-detail layouts add a second scope for their
 * detail pane ([DetailPaneContent]), because a pane swaps posts without any navigator push, and a third for
 * the row that opened it ([SharedRow]). Feature code only calls the modifiers below; they pick the right scope
 * and do nothing where there is none (tests, previews), so the same code runs on phones, foldables and tablets.
 *
 * What flies depends on the layout, decided here ([LocalPushFlights]) and not by screens. In a two-pane window
 * a row grows into the pane beside it and its parts rearrange on the way, fading in as they scale, while the row
 * keeps its own copy. In a single-pane window a pushed screen only slides: nothing flies
 * with it. Media flies into an overlay (the media viewer) and back in both.
 */

/**
 * The app's one shared element host (around the nav host). Elements only fly inside the window it's in:
 * content that Compose draws in a window of its own (a bottom sheet, a dialog, a popup) still sees the host
 * through composition locals, but its layouts aren't part of the host's hierarchy, and a match there throws
 * "layouts are not part of the same hierarchy" mid-frame (it did when the media viewer had a sheet running the post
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
        LocalPushFlights provides orbitPaneDirective().isTwoPane,
        content = {
            SharedElementTransitionLayout(modifier) {
                Box(propagateMinConstraints = true) {
                    content()
                    FlightEndings(ends)
                }
            }
        },
    )
}

/**
 * Whether elements fly along with a screen push: only in windows wide enough for two panes. On a single pane
 * the screen slide is the whole transition, and only overlays have flights.
 */
private val LocalPushFlights = compositionLocalOf { true }

/** [content] draws outside the shared element host's layout (a sheet, a dialog): its elements never fly. */
@Composable
fun NoSharedElements(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSharedElementsAllowed provides false, content = content)
}

private data class LayoutKey(val key: Any, val twoPane: Boolean)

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
 * This element (an image, an icon, a container) is the same object as the element with [key] on the
 * screen or pane being opened or closed, and flies there. [shape] is how its parent clips it at rest: the
 * flight's corners go from one end's shape to the other's on the way; null leaves it unclipped (text that keeps its own size while it moves). With a [source], it flies only if it's the one claimed in [LocalSharedElementSources].
 */
@Composable
fun Modifier.orbitSharedElement(key: Any, shape: Shape? = RectangleShape, source: Any? = null): Modifier {
    val shared = currentSharedScope() ?: return this
    if (source != null && !LocalSharedElementSources.current.isClaimed(key, source)) return this
    if (LocalRowStandIn.current || shared.leavingUnderOverlay() || shared.paneLeavingUnderOverlay()) return this
    val animated = shared.activeScope() ?: return this
    val bounds = orbitBoundsTransform(inPane = animated.isPaneFlight(shared))
    val end = rememberFlightEnd(key, shape)
    val covered = animated === shared.findAnimatedScope(OverlayCoverScope)
    val flight = LocalMediaFlight.current
    val aside = LocalRowScope.current?.transition?.isSettled == false
    SideEffect {
        end?.isCovered = covered
        end?.overlay = flight
        end?.isAside = aside
        flight?.key = key
    }
    val state = shared.rememberFlightState(key)
    val pane = shared.findAnimatedScope(DetailPaneScope)
    if (pane != null && LocalRowScope.current == null) {
        // Nothing to fade while the whole screen is pushed or covered.
        val fade = if (animated === pane) animated.flightFade(paneFlightEnter(), paneFlightExit()) else null
        return with(shared) {
            this@orbitSharedElement
                .flightEnd(shared, end)
                // Bounds rather than an element, which only draws the side that arrives: a picture going home fades
                // out on the way, while its row never stopped showing its own.
                .sharedBounds(
                    sharedContentState = state,
                    animatedVisibilityScope = animated,
                    enter = EnterTransition.None,
                    exit = ExitTransition.None,
                    boundsTransform = bounds,
                    resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                    renderInOverlayDuringTransition = end?.hasLanded != true,
                    clipInOverlayDuringTransition = flightClip(end),
                )
                .flightShrink(shared, end, state)
                .flightFade(fade, state)
                .flightCorners(shared, end, shape)
                .hiddenWhileCovered(animated, state)
        }
    }
    return with(shared) {
        this@orbitSharedElement
            .flightEnd(shared, end)
            .sharedElement(
                sharedContentState = state,
                animatedVisibilityScope = animated,
                boundsTransform = bounds,
                renderInOverlayDuringTransition = end?.hasLanded != true,
                clipInOverlayDuringTransition = flightClip(end),
            )
            .flightCorners(shared, end, shape)
            .hiddenWhileCovered(animated, state)
    }
}

/** How the two sides of an [orbitSharedBounds] flight, which look different, share its moving bounds. */
enum class FlightFit {
    /** A line or two of text, or a control: each side is scaled to fit the bounds whole. */
    Whole,

    /**
     * Content cut to a different length on each side (a post's text and its excerpt in the row): each side is
     * scaled to the bounds' width and shows as much of its top as they have room for.
     */
    Top,

    /** A control and a smaller stand-in for it (vote buttons and a bare score): each side keeps its own size. */
    Own,

    /** A whole row growing into the page it opens: each side keeps its own size, showing from its top corner. */
    Page,
}

/**
 * Text or a container whose two sides look different (a title in two type sizes, a card with more detail):
 * the bounds fly while the two contents crossfade, each scaled into the moving bounds ([fit]) so text never
 * reflows mid-flight. Never flies in a single-pane window, where only media does (see [LocalPushFlights]).
 */
@Composable
fun Modifier.orbitSharedBounds(
    key: Any,
    shape: Shape = RectangleShape,
    source: Any? = null,
    fit: FlightFit = FlightFit.Whole,
): Modifier {
    if (!LocalPushFlights.current || LocalRowStandIn.current) return this
    val shared = currentSharedScope() ?: return this
    if (source != null && !LocalSharedElementSources.current.isClaimed(key, source)) return this
    if (shared.leavingUnderOverlay()) return this
    // Only elements that fly into an overlay take its scope: a title fading out under the media viewer would
    // stay faded while a drag shows the screen through it.
    val animated = shared.activeScope(withCover = false) ?: return this
    val inPane = animated.isPaneFlight(shared)
    val cover = shared.findAnimatedScope(OverlayCoverScope)?.transition
    val bounds = orbitBoundsTransform(inPane)
    val gesture = LocalNavigationGesture.current.value
    val enter = when {
        gesture -> OrbitMotion.seekLinked()
        // The card covers what's behind it before its parts show, so they never cross the feed's text.
        fit == FlightFit.Page -> OrbitMotion.fastEffects()
        inPane -> paneFlightEnter()
        else -> OrbitMotion.defaultEffects<Float>()
    }
    val exit = when {
        gesture -> OrbitMotion.seekLinked()
        inPane -> paneFlightExit()
        else -> OrbitMotion.fastEffects<Float>()
    }
    val fade = animated.flightFade(enter, exit)
    val end = rememberFlightEnd(key, shape, isPage = fit == FlightFit.Page)
    val state = shared.rememberFlightState(key)
    return with(shared) {
        this@orbitSharedBounds.flightEnd(shared, end).sharedBounds(
            sharedContentState = state,
            animatedVisibilityScope = animated,
            enter = EnterTransition.None,
            exit = ExitTransition.None,
            boundsTransform = bounds,
            resizeMode = when (fit) {
                FlightFit.Whole -> scaleToBounds(ContentScale.Fit, Alignment.CenterStart)
                FlightFit.Top -> scaleToBounds(ContentScale.FillWidth, Alignment.TopStart)
                FlightFit.Page -> scaleToBounds(ContentScale.None, Alignment.TopStart)
                FlightFit.Own -> scaleToBounds(ContentScale.None, Alignment.CenterStart)
            },
            // Only media flies into an overlay. The host counts as flying while it does, and would lift a page that
            // matches its row above the overlay's backdrop.
            renderInOverlayDuringTransition = cover == null || cover.isSettled,
            clipInOverlayDuringTransition = when (fit) {
                // Scaled to fit, so nothing sticks out.
                FlightFit.Whole, FlightFit.Own -> flightClip(end)
                FlightFit.Top -> flightClip(end, ShowsTop)
                FlightFit.Page -> flightClip(end, shape)
            },
        ).flightShrink(shared, end, state).flightFade(fade, state)
    }
}

/** What flies into a pane fades in as it grows out of its row: the row keeps its own copy, so nothing leaves it. */
@Composable
private fun paneFlightEnter(): FiniteAnimationSpec<Float> = OrbitMotion.slowEffects()

/** And fades out as it shrinks back toward the row, sooner than it came. */
@Composable
private fun paneFlightExit(): FiniteAnimationSpec<Float> = OrbitMotion.defaultEffects()

/**
 * How far the side of a flight in this scope has faded in. Compose's own enter and exit fades cut what they fade to the
 * flying bounds, and a flight that leaves a shrunk detail is drawn beside them ([flightShrink]), so this one goes inside.
 */
@Composable
private fun AnimatedVisibilityScope.flightFade(enter: FiniteAnimationSpec<Float>, exit: FiniteAnimationSpec<Float>): State<Float> =
    transition.animateFloat(
        transitionSpec = { if (targetState == EnterExitState.Visible) enter else exit },
        label = "flightFade", // not-ui-text: animation label
        targetValueByState = { if (it == EnterExitState.Visible) 1f else 0f },
    )

private fun Modifier.flightFade(fade: State<Float>?, state: SharedTransitionScope.SharedContentState): Modifier =
    if (fade == null) this else graphicsLayer { alpha = if (state.isMatchFound) fade.value else 1f }

/**
 * A list row whose parts ([SharedRowElement]) fly into the detail pane beside it. [openInPane] says whether the
 * pane shows this row's item; null when there's no pane (a phone), where the row's screen is covered instead.
 *
 * A row never leaves the list when its item opens, but a shared element only travels between a side that leaves
 * and one that arrives. So the row runs its own transition: Visible while its item is closed, PostExit while the
 * pane shows it. Its parts fly out on the way there and home on the way back, all on that one transition.
 *
 * With a [card] key the row grows into the page the pane shows as one card ([orbitSharedPage] on the page), and the
 * parts rearrange inside it, over the card instead of over the rows they pass.
 */
@Composable
fun SharedRow(openInPane: Boolean?, card: Any?, content: @Composable () -> Unit) {
    val flight = if (openInPane == null || currentSharedScope() == null) {
        null
    } else {
        val transition = updateTransition(
            targetState = if (openInPane) EnterExitState.PostExit else EnterExitState.Visible,
            label = "SharedRow", // not-ui-text: animation label
        )
        remember(transition) { RowScope(transition) }
    }
    CompositionLocalProvider(LocalRowScope provides flight) {
        if (flight == null || card == null) {
            content()
        } else {
            Box(propagateMinConstraints = true) {
                Box(Modifier.matchParentSize().orbitSharedBounds(card, MaterialTheme.shapes.large, fit = FlightFit.Page))
                content()
            }
        }
    }
}

/** The page a [SharedRow] with the same [card] key grows into. Goes on the page's root, which needs its own background. */
@Composable
fun Modifier.orbitSharedPage(card: Any): Modifier = orbitSharedBounds(card, fit = FlightFit.Page)

/** The [SharedRow] around an element, when a pane beside the list can show its item. */
private class RowScope(override val transition: Transition<EnterExitState>) : AnimatedVisibilityScope

private val LocalRowScope = compositionLocalOf<RowScope?> { null }

/** Where the item of the [SharedRow] around an element is, for content that must not follow what the pane's copy does. */
enum class RowItemPlace {
    /** Nowhere but here (also outside any [SharedRow]): this copy is the one that flies. */
    Row,

    /** On its way to the pane beside the list, which takes over what the row was showing. */
    Leaving,

    /** In the pane. Whatever opens from there flies from the pane's copy, and the row's stays as it is. */
    Pane,

    /** On its way back from the pane. */
    Returning,
}

val rowItemPlace: RowItemPlace
    @Composable get() {
        val row = LocalRowScope.current?.transition ?: return RowItemPlace.Row
        val leaving = row.targetState == EnterExitState.PostExit
        return when {
            row.isSettled -> RowItemPlace.Row
            !leaving -> RowItemPlace.Returning
            // An overlay can open from the pane before the row's own transition has quite settled.
            row.isCovered || currentSharedScope()?.findAnimatedScope(OverlayCoverScope)?.transition?.isSettled == false -> RowItemPlace.Pane
            else -> RowItemPlace.Leaving
        }
    }

/** Inside the copy that holds a flown part's place in its row; the copy itself has nothing to fly. */
private val LocalRowStandIn = staticCompositionLocalOf { false }

/**
 * A part of a list row (its thumbnail, title, votes) that flies to the detail the row opens. [crossfade] null: the
 * same picture on both sides ([orbitSharedElement]); otherwise the sides look different ([orbitSharedBounds]).
 *
 * While the pane shows the row's item, the part that flew there is gone from the row, so a copy of [content] takes
 * its place and its taps. At rest there's only one of the two, so rows cost nothing extra while scrolling. Since
 * [content] can be on screen twice, keep what must exist once (a sheet it opens) outside.
 */
@Composable
fun SharedRowElement(
    key: Any,
    modifier: Modifier = Modifier,
    shape: Shape? = RectangleShape,
    crossfade: FlightFit? = null,
    content: @Composable () -> Unit,
) {
    val flying = if (crossfade == null) Modifier.orbitSharedElement(key, shape) else Modifier.orbitSharedBounds(key, shape ?: RectangleShape, fit = crossfade)
    val row = LocalRowScope.current
    if (row == null || LocalRowStandIn.current) {
        Box(modifier.then(flying), propagateMinConstraints = true, content = { content() })
        return
    }
    val away = !row.transition.isSettled
    Box(modifier, propagateMinConstraints = true) {
        // Accessibility finds the copy while there is one, not both.
        Box(
            if (away) Modifier.clearAndSetSemantics(properties = {}) else Modifier,
            propagateMinConstraints = true,
            content = { Box(flying, propagateMinConstraints = true, content = { Box(if (away) Modifier.graphicsLayer(alpha = 0f) else Modifier, propagateMinConstraints = true, content = { content() }) }) },
        )
        if (away) CompositionLocalProvider(LocalRowStandIn provides true, content = content)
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


/** Whether this scope runs a flight between a row and the pane beside it, rather than a push or an overlay. */
@Composable
private fun AnimatedVisibilityScope.isPaneFlight(shared: SharedElementTransitionScope): Boolean =
    this === LocalRowScope.current || this === shared.findAnimatedScope(DetailPaneScope)

@Composable
private fun orbitBoundsTransform(inPane: Boolean): BoundsTransform {
    val spec = if (inPane) OrbitMotion.paneFlight() else OrbitMotion.defaultSpatial<Rect>()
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
 * The transition an element flies in:
 * - part of a [SharedRow]: the row's own, except that a row whose item isn't open flies into an overlay (the
 *   viewer opened from its thumbnail). With the item open, the pane's copy is the one that flies there.
 * - single pane: an overlay's, always (see [LocalPushFlights]). The overlay itself has only its navigation scope.
 * - in a detail pane: the pane's while the screen itself sits still; the screen's navigation scope while it's being
 *   pushed, popped or covered, so a pane's media still flies into the media viewer and back.
 */
@Composable
private fun SharedElementTransitionScope.activeScope(withCover: Boolean = true): AnimatedVisibilityScope? {
    val cover = if (withCover) findAnimatedScope(OverlayCoverScope) else null
    val row = LocalRowScope.current
    if (row != null) return if (cover != null && !cover.transition.isSettled && row.transition.isSettled) cover else row
    if (!LocalPushFlights.current && cover != null) return cover
    val navigation = navigationScope(withCover)
    val pane = findAnimatedScope(DetailPaneScope) ?: return navigation
    if (navigation == null) return pane
    return if (navigation.transition.isSettled) pane else navigation
}

/**
 * The state of the element with [key]. An element that isn't in the navigation's scope (a row's part, anything on a
 * single pane) counts as visible on both the screen being pushed and the one it covers, and Compose would fly it from
 * one to the other. So it takes no part in flights while its screen is pushed or popped, unless an overlay's flight is
 * under way (the viewer closing onto the post it opens). Nor does anything of the item a page or a pane shows
 * ([OpenedItemKey]), on any window; names ("r/pics") do fly along with a push between two-pane screens.
 *
 * A row whose item is open in the pane also stays out while an overlay is up: that one was opened from the pane, and if
 * it shows something else (a comment's image) the pane's picture has no twin in it. Compose would take the row's for its
 * twin, and fly the post's own picture out of the row as the overlay closes. The same goes while that item is on its way
 * into the pane or out of it: the row and the pane would both claim the media, and Compose never settles two landings.
 *
 * The two layouts have elements of their own: on a fold the old layout's page leaves in the same frame as the new one's
 * arrives, and nothing should fly between them ([FoldMotion] moves the whole layout).
 */
@Composable
private fun SharedElementTransitionScope.rememberFlightState(key: Any): SharedTransitionScope.SharedContentState {
    val cover = findAnimatedScope(OverlayCoverScope)?.transition
    val push = navigationScope(withCover = false)?.transition
    val row = LocalRowScope.current?.transition
    val staysOutOfPushes = row != null || (cover != null && (key is OpenedItemKey || !LocalPushFlights.current))
    val config = remember(cover, push, row, staysOutOfPushes) {
        FlightConfig(
            enabled = {
                val overlayMoves = cover?.isSettled == false
                // The overlay came from the pane, so the row has nothing to do with it (see above).
                if (overlayMoves && row?.isSettled == false) false else !staysOutOfPushes || push == null || push.isSettled || overlayMoves
            },
        )
    }
    return rememberSharedContentState(LayoutKey(key, twoPane = LocalPushFlights.current), config)
}

/** How far the detail this is in has flown home: 0 while it's open, 1 once it has landed in its row. */
@Composable
internal fun detailFlown(): State<Float> {
    val transition = currentSharedScope()?.findAnimatedScope(DetailPaneScope)?.transition ?: return remember { mutableFloatStateOf(0f) }
    return transition.animateFloat(
        // The flight's own spec, so the two land together.
        transitionSpec = { OrbitMotion.paneFlight() },
        label = "detailFlown", // not-ui-text: animation label
        targetValueByState = { if (it == EnterExitState.PostExit) 1f else 0f },
    )
}

/** How a back gesture has shrunk the detail this is in ([OrbitListDetail]); null outside one. */
internal val LocalDetailPreview = staticCompositionLocalOf<DetailPreview?> { null }

private class FlightConfig(private val enabled: () -> Boolean) : SharedTransitionScope.SharedContentConfig {
    override val SharedTransitionScope.SharedContentState.isEnabled: Boolean get() = enabled()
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
 * True in a detail that started leaving its pane (closed, or another picked) while an overlay over it was up or closing.
 * It's no place to land any more, so the overlay's media ends where it is ([FlightEnding]) instead of following a detail
 * that fades away. Decided once, like [leavingUnderOverlay].
 */
@Composable
private fun SharedElementTransitionScope.paneLeavingUnderOverlay(): Boolean {
    if (LocalRowScope.current != null) return false
    val pane = findAnimatedScope(DetailPaneScope)?.transition ?: return false
    val cover = findAnimatedScope(OverlayCoverScope)?.transition ?: return false
    val leaving = pane.targetState == EnterExitState.PostExit
    return remember(pane, leaving) { leaving && !cover.isSettled }
}

/**
 * True once this screen has finished arriving and isn't leaving: its navigation transition (a push, the tab
 * slide, an overlay opening or closing, a back swipe) is at rest. Input keeps flowing while it's false; use it
 * for what shouldn't start mid-transition, like opening a sheet over a viewer that is still flying home.
 * True where there's no navigation scope (a sheet, a test without one).
 */
val isScreenSettled: Boolean
    @Composable get() = currentSharedScope()?.findAnimatedScope(Navigation)?.transition?.isSettled ?: true

/** True in the detail pane of a two-pane layout ([DetailPaneContent]), whose items fly out of the list and back. */
val isInDetailPane: Boolean
    @Composable get() = currentSharedScope()?.findAnimatedScope(DetailPaneScope) != null

/** True while this detail pane's item is arriving or leaving, its media on the way between the row and its place here. */
val isDetailPaneMoving: Boolean
    @Composable get() = currentSharedScope()?.findAnimatedScope(DetailPaneScope)?.transition?.isSettled == false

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
