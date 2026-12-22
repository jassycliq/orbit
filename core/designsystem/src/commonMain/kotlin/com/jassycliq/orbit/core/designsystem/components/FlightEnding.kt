@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.round
import androidx.compose.ui.util.lerp
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import kotlin.math.roundToInt

/*
 * How a flight home ends when it can't land: its row was scrolled away or its pane closed, its page is leaving for
 * another one, or something else opens. Compose drops such a flight between two frames. So a landing flight notes where
 * it is as it's drawn ([FlightFrame]), and from the very frame its home goes the host draws the media there itself, shrinking
 * and fading ([FlightEnding]). The host, because the overlay it came from can be gone at any moment.
 */

/**
 * Where a landing flight was last drawn, in the [host]: its [bounds], its corners, the part of the host it may show in
 * and what it still had of the overlay's [look].
 */
internal class FlightFrame(val host: LayoutCoordinates, val bounds: Rect, val outline: Outline, val window: Rect?, val look: MediaLook)

/** A flight ends in the air at [frame]; null when it was as good as home, where nothing is missed. */
internal class FlightEnding(val frame: FlightFrame?) {
    private val animation = Animatable(1f)

    /** How much of it is left. */
    val left: Float get() = animation.value.coerceIn(0f, 1f)

    /** It has been on screen; until then its home may still turn out to have been replaced by another. */
    var isUnderWay = false
        private set

    /** Nothing of it is left. */
    var isOver = false
        private set

    suspend fun play(spec: FiniteAnimationSpec<Float>) {
        isUnderWay = true
        if (frame != null) animation.animateTo(0f, spec)
        isOver = true
    }
}

/** The media of a [flight] on its way home, as [content] the host can draw if it has to end in the air. */
internal class FlightStandIn(val flight: MediaFlight, val content: @Composable () -> Unit) {
    var isOverlayGone = false
}

/** Hands the media of [flight], which is leaving its overlay, to the host. */
@Composable
internal fun StandInForEnding(flight: MediaFlight, content: @Composable () -> Unit) {
    val ends = LocalFlightEnds.current ?: return
    val current by rememberUpdatedState(content)
    DisposableEffect(flight, ends) {
        val standIn = FlightStandIn(flight, content = { current() })
        ends.standIns += standIn
        onDispose {
            standIn.isOverlayGone = true
            if (flight.ending?.isOver != false) ends.standIns -= standIn
        }
    }
}

/** Every flight on its way home once more, over the host's whole content but under whatever else flies. */
@Composable
internal fun FlightEndings(ends: FlightEnds) {
    ends.standIns.forEach { standIn ->
        key(
            standIn,
            block = { FlightEndingMedia(standIn.flight, onOver = { if (standIn.isOverlayGone) ends.standIns -= standIn }, standIn.content) },
        )
    }
}

/**
 * The media of [flight] once more, for its [FlightEnding]. It's composed as soon as the flight leaves and reads the ending
 * only in layout and drawing: that's how it can be there in the same frame the flight is gone from.
 */
@Composable
private fun FlightEndingMedia(flight: MediaFlight, onOver: () -> Unit, content: @Composable () -> Unit) {
    val shared = currentSharedScope() ?: return
    val spec = OrbitMotion.defaultEffects<Float>()
    val ending = flight.ending
    LaunchedEffect(ending) {
        if (ending == null) return@LaunchedEffect
        flight.end()
        ending.play(spec)
        onOver()
    }
    val path = remember { Path() }
    val overlay = with(shared) {
        Modifier.renderInSharedTransitionScopeOverlay(zIndexInOverlay = UNDER_FLIGHTS, renderInOverlay = { flight.ending != null })
    }
    Box(
        Modifier
            .layout { measurable, _ ->
                val frame = flight.ending?.frame
                val size = frame?.bounds?.size
                val placeable = measurable.measure(Constraints.fixed(size?.width?.roundToInt() ?: 0, size?.height?.roundToInt() ?: 0))
                layout(0, 0) {
                    val here = coordinates
                    if (frame != null && here != null && frame.host.isAttached) placeable.place(here.localPositionOf(frame.host, frame.bounds.topLeft).round())
                }
            }
            .then(overlay)
            .drawWithContent {
                val frame = flight.ending?.frame ?: return@drawWithContent
                val window = frame.window?.translate(-frame.bounds.left, -frame.bounds.top)
                if (window == null) drawContent() else clipRect(window.left, window.top, window.right, window.bottom) { this@drawWithContent.drawContent() }
            }
            .graphicsLayer {
                val left = flight.ending?.left ?: 0f
                alpha = left
                val look = flight.ending?.frame?.look ?: MediaLook.AtRest
                scaleX = lerp(ENDING_SCALE, 1f, left) * look.scale
                scaleY = scaleX
                translationX = look.offset.x
                translationY = look.offset.y
            }
            .drawWithContent {
                val frame = flight.ending?.frame ?: return@drawWithContent
                path.reset()
                path.addOutline(frame.outline)
                clipPath(path) { this@drawWithContent.drawContent() }
            },
        propagateMinConstraints = true,
        content = { content() },
    )
}

/** How small media gets as it fades out in the air. */
internal const val ENDING_SCALE = 0.8f

/** Compose sorts flying elements at -1. */
private const val UNDER_FLIGHTS = -2f
