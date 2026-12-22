@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import kotlin.math.abs
import kotlin.math.max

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
    return onPlaced {
        place = it
        end.place = it
        end.ends.moved(end)
    }.drawWithContent {
        val host = end.host?.takeIf { it.isAttached }
        val here = place?.takeIf { it.isAttached }
        val flies = shared.isTransitionActive && host != null && here != null
        val flight = if (flies || end.overlay != null) end.ends.flightOf(end) else null
        val look = flight?.currentLook ?: MediaLook.AtRest
        drawWithLook(look) {
            if (!flies) {
                this@drawWithContent.drawContent()
            } else {
                val bounds = Rect(host.localPositionOf(here), this@drawWithContent.size)
                val corners = flightOutline(end, shape, bounds, layoutDirection, this)
                // Noted in case the flight home can't end there ([FlightEnding]).
                end.landing = if (end.isCovered && end.ends.landing(end.key) != null) FlightFrame(host, bounds, corners, flightWindow(end, bounds), look) else null
                outline.reset()
                outline.addOutline(corners)
                clipPath(outline) {
                    this@drawWithContent.drawContent()
                    if (end.overlay == null && flight != null) drawCarriedPicture(flight)
                }
            }
        }
    }
}

private inline fun DrawScope.drawWithLook(look: MediaLook, draw: DrawScope.() -> Unit) {
    if (look == MediaLook.AtRest) return draw()
    withTransform({
        translate(look.offset.x, look.offset.y)
        scale(look.scale, look.scale)
    }) { draw() }
}

/** What the overlay was showing, over the picture at home and cropped like it, for as much as is left of it. */
private fun DrawScope.drawCarriedPicture(flight: MediaFlight) {
    val picture = flight.picture ?: return
    val alpha = flight.pictureAlpha
    val full = picture.size
    if (alpha <= 0f || full.width == 0 || full.height == 0) return
    picture.alpha = alpha
    val fill = max(size.width / full.width, size.height / full.height)
    withTransform({
        translate((size.width - full.width) / 2f, (size.height - full.height) / 2f)
        scale(fill, fill, pivot = Offset(full.width / 2f, full.height / 2f))
    }) { drawLayer(picture) }
}

/**
 * Every flight end the host knows, by shared element key, and the overlays' [MediaFlight]s between them. One per
 * [OrbitSharedElementLayout].
 */
internal class FlightEnds {
    private val flights = mutableStateListOf<MediaFlight>()

    /** The media of the flights on their way home ([FlightEndings]). */
    val standIns = mutableStateListOf<FlightStandIn>()
    private val byKey = mutableMapOf<Any, MutableList<FlightEnd>>()
    private val listeners = mutableListOf<(FlightEnd) -> Unit>()

    /** [listener] hears of every end that has been placed, in flight or at rest ([MediaFlight]). */
    fun addListener(listener: (FlightEnd) -> Unit) {
        listeners += listener
    }

    fun removeListener(listener: (FlightEnd) -> Unit) {
        listeners -= listener
    }

    fun moved(end: FlightEnd) {
        for (index in listeners.indices.reversed()) listeners[index](end)
    }

    /** The flight [end] draws: the one it's in the overlay of, or the one it's the other end of. */
    fun flightOf(end: FlightEnd): MediaFlight? =
        end.overlay ?: if (end.isCovered) flights.lastOrNull { it.key == end.key && it.ending == null && !it.hasEnded } else null

    /** Whether something with [key] is there to fly into an overlay and back. */
    fun canFly(key: Any?): Boolean = key != null && of(key).any { it.overlay == null && it.rest != null && !it.isAside }

    fun add(flight: MediaFlight) {
        flights += flight
    }

    fun remove(flight: MediaFlight) {
        flights -= flight
    }

    /**
     * [flight]'s overlay is up. Whatever is still landing makes way for it, unless it's the same media, which turns around
     * where it is.
     */
    fun opened(flight: MediaFlight) {
        for (other in flights) {
            if (other === flight || !other.isLeaving) continue
            if (other.key == flight.key) {
                // Its thumbnail takes off again, so it's no longer where something has landed.
                other.home = null
            } else if (other.phase == FlightPhase.Landing) {
                val home = of(other.key ?: continue).firstOrNull { it.isCovered && it.landing != null } ?: continue
                other.home = home
                end(other, home)
            }
        }
    }

    /** The flight on its way home to [key]. Read while drawing, so a flight that starts landing is noticed. */
    fun landing(key: Any): MediaFlight? = flights.firstOrNull { it.key == key && it.phase == FlightPhase.Landing }

    /** [flight] can't land on [home] any more, in the frame being built: it ends where it was in the last one. */
    private fun end(flight: MediaFlight, home: FlightEnd) {
        val frame = home.landing ?: return
        home.landing = null
        val rest = home.rest
        val isHome = rest != null && frame.look.scale < 1f + AS_GOOD_AS_HOME && distance(frame.bounds, rest) <= AS_GOOD_AS_HOME * (rest.width + rest.height)
        flight.ending = FlightEnding(frame.takeUnless { isHome })
        // Compose only announces a write made while it applies changes once their frame has drawn.
        Snapshot.sendApplyNotifications()
    }

    fun add(end: FlightEnd) {
        for (flight in flights) {
            if (flight.key != end.key) continue
            flight.hasLostHome = false
            // The media has another place to land after all (the page being opened shows it too), and flies on there.
            if (flight.ending?.isUnderWay == false) flight.ending = null
        }
        byKey.getOrPut(end.key) { mutableListOf() }.add(end)
    }

    fun of(key: Any): List<FlightEnd> = byKey[key].orEmpty()

    fun remove(end: FlightEnd) {
        val ends = byKey[end.key] ?: return
        ends.remove(end)
        if (ends.isEmpty()) byKey.remove(end.key)
        if (!end.isCovered) return
        val landing = landing(end.key)
        if (landing != null) end(landing, end)
        flights.forEach { if (it.key == end.key && it.isHeldBySwipe && home(end.key) == null) it.hasLostHome = true }
    }

    /** Where an overlay's element with [key] lands when the overlay closes, if anywhere. */
    fun home(key: Any): FlightEnd? = byKey[key]?.firstOrNull { it.isCovered && it.rest != null }

    /** The other end of [end]'s flight: of the elements with its key, the one nearest the flying [bounds]. */
    fun otherEnd(end: FlightEnd, bounds: Rect): FlightEnd? =
        byKey[end.key]?.filter { it !== end && it.rest != null }?.minByOrNull { distance(it.rest!!, bounds) }
}

/**
 * One element taking part in flights: its [shape] at rest (null: unclipped), where it rests and what its
 * containers let show, in host coordinates. [preview] is how a back gesture has shrunk the detail it's in, if it is in
 * one; it rounds the corners of the detail itself ([isPage]).
 */
internal class FlightEnd(val key: Any, val shape: Shape?, val ends: FlightEnds, val preview: DetailPreview?, private val isPage: Boolean) {
    var host: LayoutCoordinates? = null
    var hostSize: Size = Size.Unspecified
    var restSize: Size = Size.Unspecified
    var rest: Rect? = null

    /** The element itself, wherever a flight has it. */
    var place: LayoutCoordinates? = null

    /** The element is where its layout puts it: no flight has it anywhere else. */
    fun isAtRest(shared: SharedTransitionScope): Boolean {
        val host = host?.takeIf { it.isAttached } ?: return false
        val here = place?.takeIf { it.isAttached } ?: return false
        val size = restSize.takeIf { it.isSpecified() } ?: return false
        val home = with(shared) { host.localLookaheadPositionOf(here) }
        return distance(Rect(home, size), Rect(host.localPositionOf(here), here.size.toSize())) <= LANDED_SLOP
    }

    /** The edges its containers cut it at; an edge nothing cuts is infinite. */
    var viewport: Rect = Unbounded

    /** Under an overlay: it's what flew into it, and where that lands. */
    var isCovered = false

    /** The flight of the overlay it's in; null for everything else. */
    var overlay: MediaFlight? = null

    /** Part of a row whose item is open beside it, so the copy there flies instead. */
    var isAside = false

    /**
     * What flew home to it has landed, though the window's flights go on. It's part of its page again: drawn there, under
     * what the page has over it (the row's own video), not in the overlay on top of everything.
     */
    var hasLanded by mutableStateOf(false)

    /** The last frame of the flight that's landing here; null when none is. */
    var landing: FlightFrame? = null

    /** How much of the back gesture's shrink is left on the way home ([DetailPreview.flightScale]); null when there is none. */
    fun shrink(): FlightShrink? {
        val scale = preview?.flightScale?.takeIf { it < 1f } ?: return null
        val place = preview.place?.takeIf { it.isAttached } ?: return null
        val host = host?.takeIf { it.isAttached } ?: return null
        return FlightShrink(scale, host.localPositionOf(place, place.size.toSize().center))
    }

    /** Rounded by a back gesture, whatever its [shape]. */
    val isRounded: Boolean get() = isPage && preview != null && preview.scale < 1f

    /** Its corners on something of [size]; null if its shape has none to blend. */
    fun corners(size: Size, layoutDirection: LayoutDirection, density: Density): RoundRect? =
        if (preview != null && isRounded) {
            RoundRect(size.toRect(), CornerRadius(with(density) { preview.corner.toPx() }))
        } else {
            shape?.createOutline(size, layoutDirection, density)?.corners()
        }
}

/** Everything in a flight is drawn at [scale] around [pivot] (in the host), the way the whole detail was. */
internal class FlightShrink(val scale: Float, val pivot: Offset)

/**
 * Draws a flight as small as a back gesture has left its detail ([FlightEnd.shrink]). The flight is drawn by the host,
 * outside the detail, so the detail's own shrinking doesn't reach it.
 */
internal fun Modifier.flightShrink(shared: SharedTransitionScope, end: FlightEnd?, state: SharedTransitionScope.SharedContentState): Modifier {
    if (end?.preview == null) return this
    var place: LayoutCoordinates? = null
    return onPlaced { place = it }.drawWithContent {
        val shrink = if (shared.isTransitionActive && state.isMatchFound) end.shrink() else null
        val host = end.host?.takeIf { it.isAttached }
        val here = place?.takeIf { it.isAttached }
        if (shrink == null || host == null || here == null) {
            drawContent()
        } else {
            scale(shrink.scale, pivot = here.localPositionOf(host, shrink.pivot), block = { this@drawWithContent.drawContent() })
        }
    }
}

internal val LocalFlightEnds = staticCompositionLocalOf<FlightEnds?> { null }

private val Unbounded = Rect(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)

/** This element's [FlightEnd], registered with the host while it's composed; null outside a host. */
@Composable
internal fun rememberFlightEnd(key: Any, shape: Shape?, isPage: Boolean = false): FlightEnd? {
    val ends = LocalFlightEnds.current ?: return null
    val preview = LocalDetailPreview.current
    val end = remember(ends, key, shape, preview, isPage) { FlightEnd(key, shape, ends, preview, isPage) }
    DisposableEffect(end) {
        ends.add(end)
        onDispose { ends.remove(end) }
    }
    return end
}

/**
 * Records [end]'s resting bounds (its lookahead layout, so a running flight doesn't move it) and, while
 * nothing flies or only an overlay's media does, the edges its containers cut it at. Goes before the shared element modifier, which doesn't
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
        // A screen under an overlay holds still while media flies home to it, and may already be scrolling.
        if (!shared.isTransitionActive || end.isCovered) end.viewport = cutEdges(host, coordinates)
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

/** How far off home, all four edges together, a picture still counts as there: less than a pixel each. */
private const val LANDED_SLOP = 3f

/** How near home, all four edges together, a flight that's cut short can simply be there: a part of its home's size. */
private const val AS_GOOD_AS_HOME = 0.05f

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
            end?.shrink()?.let { shrink ->
                outline.translate(-shrink.pivot)
                outline.transform(Matrix().apply { scale(shrink.scale, shrink.scale) })
                outline.translate(shrink.pivot)
            }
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
    if (ends.all { it.shape == shape && !it.isRounded } || own.corners() == null) return own
    var total = 0f
    var topLeft = Offset.Zero
    var topRight = Offset.Zero
    var bottomRight = Offset.Zero
    var bottomLeft = Offset.Zero
    ends.forEach {
        val rest = it.rest ?: return@forEach
        val corners = it.corners(bounds.size, layoutDirection, density) ?: return@forEach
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

internal fun distance(a: Rect, b: Rect): Float =
    abs(a.left - b.left) + abs(a.top - b.top) + abs(a.right - b.right) + abs(a.bottom - b.bottom)
