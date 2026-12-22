@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import kotlin.math.abs

/*
 * Flights that land under the app's bars.
 *
 * Compose draws a flying element in the shared element host's overlay, above everything, including the tab
 * bar, the navigation rail and top bars. An element whose home is cut off by its container (a feed row half
 * under the bottom bar, a list scrolled under a top bar) would land on top of that bar and then snap behind
 * it. So each end of a flight records where it rests and which of its edges its containers cut ("its
 * viewport"), and the flight is clipped to a window that moves from one end's viewport to the other's as the
 * element travels: it leaves a row from under the bar, and slides back under it on the way home.
 *
 * The corners travel the same way. Compose clips a flight with one end's shape from its first frame to its last,
 * so a rounded thumbnail would turn square the moment it takes off for the media viewer. Each end records its
 * shape too, and the flight's corners go from one end's to the other's with the distance covered ([flightOutline]).
 */

/** Cuts a flight at the bottom of its bounds only, for content as wide as them that goes on below. */
internal val ShowsTop: Shape = GenericShape { size, _ -> addRect(Rect(-size.width, -size.height, size.width * 2, size.height)) }

/**
 * Clips a flight whose content always has the size of its bounds to its corners on the way ([flightOutline]). It
 * clips the content itself, not the flight in the host's overlay: Compose can draw the overlay before the element
 * has worked out its clip, so a flight's first frame came out square and its second still cut to where it had been.
 */
internal fun Modifier.flightCorners(shared: SharedTransitionScope, end: FlightEnd?, shape: Shape?): Modifier {
    if (end == null || shape == null) return this
    val outline = Path()
    var place: LayoutCoordinates? = null
    return onPlaced { place = it }.drawWithContent {
        val host = end.host?.takeIf { it.isAttached }
        val here = place?.takeIf { it.isAttached }
        if (!shared.isTransitionActive || host == null || here == null) {
            drawContent()
        } else {
            outline.reset()
            outline.addOutline(flightOutline(end, shape, Rect(host.localPositionOf(here), size), layoutDirection, this))
            clipPath(outline) { this@drawWithContent.drawContent() }
        }
    }
}

/** Every flight end the host knows, by shared element key. One per [OrbitSharedElementLayout]. */
internal class FlightEnds {
    private val byKey = mutableMapOf<Any, MutableList<FlightEnd>>()

    fun add(end: FlightEnd) {
        byKey.getOrPut(end.key) { mutableListOf() }.add(end)
    }

    fun of(key: Any): List<FlightEnd> = byKey[key].orEmpty()

    fun remove(end: FlightEnd) {
        val ends = byKey[end.key] ?: return
        ends.remove(end)
        if (ends.isEmpty()) byKey.remove(end.key)
    }

    /** The other end of [end]'s flight: of the elements with its key, the one nearest the flying [bounds]. */
    fun otherEnd(end: FlightEnd, bounds: Rect): FlightEnd? =
        byKey[end.key]?.filter { it !== end && it.rest != null }?.minByOrNull { distance(it.rest!!, bounds) }
}

/**
 * One element taking part in flights: its [shape] at rest (null: unclipped), where it rests and what its
 * containers let show, in host coordinates.
 */
internal class FlightEnd(val key: Any, val shape: Shape?, val ends: FlightEnds) {
    var host: LayoutCoordinates? = null
    var hostSize: Size = Size.Unspecified
    var restSize: Size = Size.Unspecified
    var rest: Rect? = null

    /** The edges its containers cut it at; an edge nothing cuts is infinite. */
    var viewport: Rect = Unbounded
}

internal val LocalFlightEnds = staticCompositionLocalOf<FlightEnds?> { null }

private val Unbounded = Rect(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)

/** This element's [FlightEnd], registered with the host while it's composed; null outside a host. */
@Composable
internal fun rememberFlightEnd(key: Any, shape: Shape?): FlightEnd? {
    val ends = LocalFlightEnds.current ?: return null
    val end = remember(ends, key, shape) { FlightEnd(key, shape, ends) }
    DisposableEffect(end) {
        ends.add(end)
        onDispose { ends.remove(end) }
    }
    return end
}

/**
 * Records [end]'s resting bounds (its lookahead layout, so a running flight doesn't move it) and, while
 * nothing flies, the edges its containers cut it at. Goes before the shared element modifier, which doesn't
 * move this node, only what it draws. Positions update on every move (a list scrolling the row), not only
 * when the element itself lays out again.
 */
internal fun Modifier.flightEnd(shared: SharedTransitionScope, end: FlightEnd?): Modifier {
    if (end == null) return this
    return layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        if (isLookingAhead) end.restSize = Size(placeable.width.toFloat(), placeable.height.toFloat())
        layout(placeable.width, placeable.height) {
            placeable.place(0, 0)
            end.host = with(shared) { lookaheadScopeCoordinates }
        }
    }.onGloballyPositioned { coordinates ->
        val host = end.host ?: return@onGloballyPositioned
        if (!host.isAttached) return@onGloballyPositioned
        end.hostSize = host.size.toSize()
        val size = end.restSize.takeIf { it.isSpecified() } ?: coordinates.size.toSize()
        with(shared) { end.rest = Rect(host.localLookaheadPositionOf(coordinates), size) }
        if (!shared.isTransitionActive) end.viewport = cutEdges(host, coordinates)
    }
}

private fun Size.isSpecified(): Boolean = this != Size.Unspecified

/** Where [coordinates]' containers clip it, edge by edge; an uncut edge stays infinite. */
private fun cutEdges(host: LayoutCoordinates, coordinates: LayoutCoordinates): Rect {
    val full = host.localBoundingBoxOf(coordinates, clipBounds = false)
    val shown = host.localBoundingBoxOf(coordinates, clipBounds = true)
    // Scrolled fully out of its container: nothing to land under.
    if (shown.width <= 0f || shown.height <= 0f) return Unbounded
    return Rect(
        left = if (shown.left > full.left + CUT_SLOP) shown.left else Float.NEGATIVE_INFINITY,
        top = if (shown.top > full.top + CUT_SLOP) shown.top else Float.NEGATIVE_INFINITY,
        right = if (shown.right < full.right - CUT_SLOP) shown.right else Float.POSITIVE_INFINITY,
        bottom = if (shown.bottom < full.bottom - CUT_SLOP) shown.bottom else Float.POSITIVE_INFINITY,
    )
}

private const val CUT_SLOP = 0.5f

/** How much of the way, from a cut end, the flight stays inside that end's viewport. */
private const val HELD = 0.5f

/**
 * A flight's clip: [shape] (null: none) around the flying bounds, its corners on their way to the other end's, cut to the window between both ends'
 * viewports at the point the flight has reached.
 */
internal fun flightClip(end: FlightEnd?, shape: Shape? = null): SharedTransitionScope.OverlayClip = FlightClip(end, shape)

private class FlightClip(private val end: FlightEnd?, private val shape: Shape?) : SharedTransitionScope.OverlayClip {
    private val outline = Path()
    private val window = Path()
    private val clip = Path()

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path? {
        val visible = end?.let { flightWindow(it, bounds) }
        if (shape == null && visible == null) return null
        outline.reset()
        if (shape != null) {
            outline.addOutline(flightOutline(end, shape, bounds, layoutDirection, density))
            outline.translate(bounds.topLeft)
        }
        if (visible == null) return outline
        window.reset()
        window.addRect(visible)
        if (shape == null) return window
        clip.reset()
        clip.op(outline, window, PathOperation.Intersect)
        return clip
    }
}

/**
 * The outline of a flight at [bounds] (placed at the origin): its corner radii are the average of its ends',
 * each weighing more the nearer the flight is to it. Between two ends that's a straight blend from one to the
 * other. With more (a row, the open post and the viewer all show the same media) the radii still never jump,
 * whichever two the flight runs between. A [shape] that isn't a rounded rectangle has no radii to blend and is
 * used as it is.
 */
internal fun flightOutline(end: FlightEnd?, shape: Shape, bounds: Rect, layoutDirection: LayoutDirection, density: Density): Outline {
    val own = shape.createOutline(bounds.size, layoutDirection, density)
    val ends = end?.ends?.of(end.key).orEmpty()
    if (ends.all { it.shape == shape } || own.corners() == null) return own
    var total = 0f
    var topLeft = Offset.Zero
    var topRight = Offset.Zero
    var bottomRight = Offset.Zero
    var bottomLeft = Offset.Zero
    ends.forEach {
        val rest = it.rest ?: return@forEach
        val corners = it.shape?.createOutline(bounds.size, layoutDirection, density)?.corners() ?: return@forEach
        val weight = 1f / (distance(rest, bounds) + AT_REST)
        total += weight
        topLeft += corners.topLeftCornerRadius.toOffset() * weight
        topRight += corners.topRightCornerRadius.toOffset() * weight
        bottomRight += corners.bottomRightCornerRadius.toOffset() * weight
        bottomLeft += corners.bottomLeftCornerRadius.toOffset() * weight
    }
    if (total == 0f) return own
    return Outline.Rounded(
        RoundRect(
            rect = bounds.size.toRect(),
            topLeft = (topLeft / total).toCornerRadius(),
            topRight = (topRight / total).toCornerRadius(),
            bottomRight = (bottomRight / total).toCornerRadius(),
            bottomLeft = (bottomLeft / total).toCornerRadius(),
        ),
    )
}

/** Keeps the weight of the end a flight sits exactly on finite, in px; too small to show in its corners. */
private const val AT_REST = 0.1f

private fun Outline.corners(): RoundRect? = when (this) {
    is Outline.Rectangle -> RoundRect(rect)
    is Outline.Rounded -> roundRect
    is Outline.Generic -> null
}

private fun CornerRadius.toOffset() = Offset(x, y)

private fun Offset.toCornerRadius() = CornerRadius(x, y)

/**
 * The part of the host a flight at [bounds] may draw in: [end]'s viewport for the half of the way nearest
 * [end], the other end's at the other end, and opening from one to the other over the half in between (both
 * cut: moving between them all the way). Held
 * at a cut end's viewport over that half, the element stays under a bar while it's near the row the bar cuts
 * (the bar shows by then: the overlay's backdrop fades faster than the media flies). Null when neither end is
 * cut.
 */
internal fun flightWindow(end: FlightEnd, bounds: Rect): Rect? {
    val other = end.ends.otherEnd(end, bounds)
    val ownCut = end.viewport != Unbounded
    val otherCut = other != null && other.viewport != Unbounded
    if (!ownCut && !otherCut) return null
    val hostSize = end.hostSize.takeIf { it.isSpecified() } ?: return null
    val host = Rect(Offset.Zero, hostSize)
    val rest = end.rest ?: return null
    // An end that hasn't laid out at rest yet (an overlay opening) fills the host, like the media viewer.
    val otherRest = other?.rest ?: host
    val fromHere = distance(rest, bounds)
    val fromThere = distance(otherRest, bounds)
    val travelled = if (fromHere + fromThere == 0f) 0f else fromHere / (fromHere + fromThere)
    // Both ends cut (a row flying to a post header under its top bar): move from one window to the other.
    val opened = when {
        ownCut && otherCut -> travelled
        ownCut -> ((travelled - HELD) / (1f - HELD)).coerceIn(0f, 1f)
        else -> (travelled / (1f - HELD)).coerceIn(0f, 1f)
    }
    return lerp(end.viewport.within(host), (other?.viewport ?: Unbounded).within(host), opened)
}

/** The viewport with its infinite edges brought in to the host's. */
private fun Rect.within(host: Rect): Rect = Rect(
    left = left.coerceAtLeast(host.left),
    top = top.coerceAtLeast(host.top),
    right = right.coerceAtMost(host.right),
    bottom = bottom.coerceAtMost(host.bottom),
)

private fun distance(a: Rect, b: Rect): Float =
    abs(a.left - b.left) + abs(a.top - b.top) + abs(a.right - b.right) + abs(a.bottom - b.bottom)
