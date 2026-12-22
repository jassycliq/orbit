package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import kotlin.math.roundToInt

/**
 * A finger dragging an overlay's media away, as the start of its flight home: the media takes on the size, proportions
 * and corners of the element it came from the further it's dragged, while the finger keeps hold of the spot it grabbed.
 * Letting go to close flies it on from there, so a slow drag, a flick and a back swipe are all the same motion.
 *
 * It resizes the media in layout, not with a graphics layer, because flights take off from laid-out bounds. It's also
 * the [Shape] the media has for that flight.
 */
@Stable
class FlightDrag internal constructor(private val ends: FlightEnds?, private val key: Any?) : Shape {
    /** How much of the way home the media has shrunk, 0 to 1. The drag's distance goes on the media separately. */
    var fraction by mutableFloatStateOf(0f)

    /** Where the finger took hold, from the middle of the media. */
    var grab by mutableStateOf(Offset.Zero)

    private val home: FlightEnd? get() = if (key == null) null else ends?.home(key)

    /** The media has a place to go home to, and is being dragged there. */
    val isUnderWay: Boolean get() = fraction > 0f && home != null

    internal fun sizeOf(full: Size): Size = home?.rest?.let { lerp(full, it.size, fraction) } ?: full

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val to = home?.takeIf { fraction > 0f } ?: return Outline.Rectangle(size.toRect())
        val corners = to.rest?.let { to.corners(it.size, layoutDirection, density) } ?: return Outline.Rectangle(size.toRect())
        return Outline.Rounded(
            RoundRect(
                rect = size.toRect(),
                topLeft = corners.topLeftCornerRadius.part(),
                topRight = corners.topRightCornerRadius.part(),
                bottomRight = corners.bottomRightCornerRadius.part(),
                bottomLeft = corners.bottomLeftCornerRadius.part(),
            ),
        )
    }

    private fun CornerRadius.part() = CornerRadius(x * fraction, y * fraction)
}

/** The [FlightDrag] of the overlay element with [key]; null [key] for one that flies nowhere. */
@Composable
fun rememberFlightDrag(key: Any?): FlightDrag {
    val ends = LocalFlightEnds.current
    val drag = remember(ends, key) { FlightDrag(ends, key) }
    val flight = currentMediaFlight()
    SideEffect { flight.drag = drag }
    return drag
}

/**
 * An overlay's media: the shared element with [key] that flies out of its thumbnail and home again, moved by [drag] before
 * that. It fills the layout it's in, which has a fixed size, and is only drawn while [visible]. It always has an ending:
 * with no home left when the overlay closes (its row has gone from the list) it shrinks where it is as the overlay fades
 * around it, and one that loses its home on the way there ends in the air ([FlightEnding]).
 */
@Composable
fun OrbitFlyingMedia(key: Any, drag: FlightDrag, visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val flight = currentMediaFlight()
    val ends = LocalFlightEnds.current
    val leaving = flight.isLeaving
    val hasHome = remember(flight, ends, key, leaving) { !leaving || ends?.home(key) != null } && !flight.hasLostHome
    val shrink = flight.endingScale()
    val element = when {
        flight.hasEnded -> Modifier
        hasHome -> Modifier.orbitSharedElement(key, drag).clip(drag)
        else -> Modifier.graphicsLayer {
            scaleX = shrink.value
            scaleY = shrink.value
        }.clip(drag)
    }
    Box(modifier) {
        Box(
            Modifier
                .draggedLayout(drag)
                .then(element)
                .graphicsLayer { alpha = if (visible && flight.ending == null) 1f else 0f },
            propagateMinConstraints = true,
            content = { content() },
        )
    }
    if (leaving) StandInForEnding(flight, content)
}

/** Shrinks as the overlay leaves, on the spec it fades with, and under the finger of a back swipe. */
@Composable
private fun MediaFlight.endingScale(): State<Float> {
    val overlay = transition ?: return remember { mutableFloatStateOf(1f) }
    val gesture = LocalNavigationGesture.current.value
    return overlay.animateFloat(
        transitionSpec = { if (gesture) OrbitMotion.seekLinked() else OrbitMotion.fastEffects() },
        label = "flightEnding", // not-ui-text: animation label
        targetValueByState = { if (it == EnterExitState.PostExit) ENDING_SCALE else 1f },
    )
}

private fun Modifier.draggedLayout(drag: FlightDrag): Modifier = layout { measurable, constraints ->
    val full = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
    val size = drag.sizeOf(full)
    val placeable = measurable.measure(Constraints.fixed(size.width.roundToInt(), size.height.roundToInt()))
    layout(constraints.maxWidth, constraints.maxHeight) {
        // Shrinks toward the finger; one that grabbed beside the media holds its nearest edge.
        val x = (full.width / 2 + drag.grab.x).coerceIn(0f, full.width)
        val y = (full.height / 2 + drag.grab.y).coerceIn(0f, full.height)
        val drawn = Size(placeable.width.toFloat(), placeable.height.toFloat())
        placeable.place((x * (1f - drawn.width / full.width)).roundToInt(), (y * (1f - drawn.height / full.height)).roundToInt())
    }
}
