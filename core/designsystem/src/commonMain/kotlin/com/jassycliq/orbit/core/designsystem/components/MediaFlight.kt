@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Transition
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.observeReads
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Where a [MediaFlight] is. Who owns touches, the picture, the video and the system bars follows from it alone. */
enum class FlightPhase {
    /** On its way out of its thumbnail (or back there after a gesture was given up). The overlay owns everything. */
    Opening,

    /** At rest in the overlay. */
    Open,

    /** Under a finger that may close it: a drag, or a back swipe. The overlay still owns every input. */
    Held,

    /** Closed and on its way home. It only draws and plays: input, system bars and rotation are the screen's underneath. */
    Landing,

    /** Home: its thumbnail shows the picture it came with, and the overlay's copy is done. */
    Landed,
}

/** How an overlay shows its media: [scale]d around its middle and moved by [offset] from where it rests. */
@Immutable
data class MediaLook(val scale: Float = 1f, val offset: Offset = Offset.Zero) {
    /** With only [part] of it left: 1 is all of it, 0 the media at rest. */
    internal fun fading(part: Float): MediaLook = if (part == 1f) this else MediaLook(1f + (scale - 1f) * part, offset * part)

    internal companion object {
        val AtRest = MediaLook()
    }
}

/**
 * One trip of media from its thumbnail into an overlay (the media viewer) and home again. There is one per opened overlay,
 * from its first frame until it's gone ([MediaFlightHost] makes it), and everything that depends on whether that media is
 * still flying asks it, rather than working it out from Compose's transitions: those end at different moments, and some
 * belong to the whole window.
 */
@Stable
class MediaFlight internal constructor(internal val transition: Transition<EnterExitState>?, private val isOnTop: () -> Boolean) {
    private var isOnStack by mutableStateOf(true)
    private var isLanded by mutableStateOf(false)
    private var backSwipe by mutableStateOf<Float?>(null)
    internal var drag by mutableStateOf<FlightDrag?>(null)

    private var look by mutableStateOf<() -> MediaLook>({ MediaLook.AtRest })

    /** How much of the overlay's look the media still has: 1 while it's up, down to 0 on the way home. */
    internal var lookLeft by mutableStateOf<State<Float>?>(null)

    /** What the overlay was showing, for a home that shows something else (an album's cover). It fades into that as it lands. */
    internal var picture by mutableStateOf<GraphicsLayer?>(null)

    /** How the flying media is drawn on top of where its flight has it. Read while drawing. */
    internal val currentLook: MediaLook get() = look().fading(left)

    /** How much of [picture] still covers the picture at home. It has gone by the time it's there. */
    internal val pictureAlpha: Float get() = (left / PICTURE_FADES_FROM).coerceAtMost(1f)

    private val left: Float get() = (lookLeft?.value ?: 1f).coerceAtLeast(0f)

    /** The shared element that flies. */
    internal var key: Any? = null

    /** The home it came to rest on, for as long as its overlay is still around. */
    internal var home: FlightEnd? = null
        set(value) {
            field?.hasLanded = false
            field = value
            value?.hasLanded = true
        }

    /** Its thumbnail went while a back swipe held it. */
    internal var hasLostHome by mutableStateOf(false)

    /** Set in the frame its home went while it was landing. */
    internal var ending by mutableStateOf<FlightEnding?>(null)

    /** It ends in the air ([ending]), so it takes part in no other flight any more. */
    internal var hasEnded by mutableStateOf(false)
        private set
    private val landingListeners = mutableListOf<(Boolean) -> Unit>()

    /** The overlay is on its way out: closed, or under a back swipe. */
    val isLeaving: Boolean get() = transition?.targetState == EnterExitState.PostExit

    val phase: FlightPhase
        get() = when {
            isLeaving && isOnStack -> FlightPhase.Held
            isLeaving -> if (isLanded) FlightPhase.Landed else FlightPhase.Landing
            drag?.isUnderWay == true -> FlightPhase.Held
            transition == null || (transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible) -> FlightPhase.Open
            else -> FlightPhase.Opening
        }

    /** Its video still has something to play for. False once it has landed, also under a back swipe that took it all the way. */
    val isPlaying: Boolean get() = !(isLeaving && isLanded)

    /** Whether the overlay is what's mostly on screen, for what can only follow one of the two (system bar icons). */
    val isOverlayShowing: Boolean
        get() = when {
            isLeaving -> isOnStack && (backSwipe ?: 0f) < 0.5f
            else -> true
        }

    /**
     * Closes the overlay with [pop], unless it's closed already. Every way out goes through here (its buttons, a flick, back),
     * so two of them together never close the screen underneath as well.
     */
    fun close(pop: () -> Unit) {
        if (isOnTop()) pop()
    }

    /**
     * How the overlay shows its media right now (zoomed, or halfway to an album's next page). The flight has it too, on
     * the way in and as it takes off for home, so a pinch shows at once and closing never snaps back first.
     * [look] is asked while drawing.
     */
    fun carry(look: () -> MediaLook) {
        this.look = look
    }

    /** A back swipe has come this far toward closing it; null when there is none. */
    fun swipeBack(fraction: Float?) {
        backSwipe = fraction
    }

    internal fun update(isOnStack: Boolean) {
        this.isOnStack = isOnStack
    }

    internal fun land(landed: Boolean) {
        if (isLanded == landed) return
        isLanded = landed
        landingListeners.toList().forEach { it(landed) }
    }

    /** Its [ending] is on screen, so its thumbnail and its video are done with it. */
    internal fun end() {
        hasEnded = true
        land(true)
    }

    internal fun addLandingListener(listener: (Boolean) -> Unit) {
        landingListeners += listener
    }

    internal fun removeLandingListener(listener: (Boolean) -> Unit) {
        landingListeners -= listener
    }

    internal val isHeldBySwipe: Boolean get() = isLeaving && isOnStack
}

/** The flight of the overlay around this content; null in any other screen. */
val LocalMediaFlight = staticCompositionLocalOf<MediaFlight?> { null }

/** [LocalMediaFlight], or for an overlay shown as an ordinary screen (opened from a link) one that has nowhere to land. */
@Composable
fun currentMediaFlight(): MediaFlight {
    LocalMediaFlight.current?.let { return it }
    val transition = currentSharedScope()?.navigationScope()?.transition
    return remember(transition) { MediaFlight(transition, isOnTop = { true }) }
}

/**
 * The shared element an overlay's media flies as, when it shows one of several (an album's pictures). [own] is the one
 * that shows this picture, [shared] the one that stands for all of them. It comes in from its own place or not at all, and
 * goes home to its own if that's there, else to the [shared] one. While it's in the air it keeps what it has.
 */
@Composable
fun rememberFlightKey(own: Any?, shared: Any?): Any? {
    val flight = currentMediaFlight()
    val ends = LocalFlightEnds.current
    val key = remember(flight, ends) { FlightKey(own.takeIf { own == shared || ends?.canFly(own) == true }) }
    if (flight.phase == FlightPhase.Open) key.current = own.takeIf { ends?.canFly(own) == true } ?: shared
    return key.current
}

private class FlightKey(var current: Any?)

/**
 * An overlay's [content] and its [MediaFlight], in the scope that animates the overlay. [isOnStack] turns false when it's
 * closed; [isOnTop] is asked at the moment something closes it, and has to know of a pop made in the same frame.
 */
@Composable
fun AnimatedVisibilityScope.MediaFlightHost(
    isOnStack: Boolean,
    isOnTop: () -> Boolean = { isOnStack },
    onFlight: (MediaFlight) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val onTop by rememberUpdatedState(isOnTop)
    val flight = remember(transition) { MediaFlight(transition, isOnTop = { onTop() }) }
    val ends = LocalFlightEnds.current
    SideEffect {
        flight.update(isOnStack)
        if (isOnStack) onFlight(flight)
    }
    ProvideAnimatedTransitionScope(Navigation, this) {
        val landing = Modifier.trackLanding(flight)
        CompositionLocalProvider(
            LocalMediaFlight provides flight,
            content = { Box(landing, propagateMinConstraints = true, content = { content() }) },
        )
        // After the content, whose shared element says which media this is.
        SideEffect { if (isOnStack) ends?.opened(flight) }
    }
}

/**
 * Runs [onChange] with true when the overlay's media has landed, so whatever its screen was still showing of it can be
 * handed over: the overlay stays in composition for a while after that. It comes before the first frame at rest is drawn;
 * composition would only find out in the next one. A flight that takes off again (a back swipe let go) gives a false.
 */
@Composable
fun OnFlightLanded(onChange: (landed: Boolean) -> Unit) {
    val flight = LocalMediaFlight.current ?: return
    val current by rememberUpdatedState(onChange)
    DisposableEffect(flight) {
        val listener = { landed: Boolean -> current(landed) }
        flight.addLandingListener(listener)
        onDispose { flight.removeLandingListener(listener) }
    }
}

@Composable
private fun Modifier.trackLanding(flight: MediaFlight): Modifier {
    val shared = currentSharedScope() ?: return this
    val ends = LocalFlightEnds.current ?: return this
    return then(LandingElement(flight, shared, ends))
}

private data class LandingElement(val flight: MediaFlight, val shared: SharedTransitionScope, val ends: FlightEnds) :
    ModifierNodeElement<LandingNode>() {
    override fun create() = LandingNode(flight, shared, ends)

    override fun update(node: LandingNode) = node.set(flight, shared, ends)
}

/**
 * Finds out when [flight] has landed: its picture has come to rest on its own home, whatever else is flying in the window.
 * Compose doesn't say so for one element. It does say when nothing flies any more, which also counts, as a flight can end
 * without its last stretch being seen.
 */
private class LandingNode(private var flight: MediaFlight, private var shared: SharedTransitionScope, private var ends: FlightEnds) :
    Modifier.Node(), ObserverModifierNode {
    /** Something flew since it started leaving. */
    private var hasFlown = false

    /** The picture has been away from its home on this trip, so finding it there means it came back. */
    private var hasLeft = false
    private var settling: Job? = null
    private val onMoved = { end: FlightEnd -> if (end.key == flight.key && end.isCovered) homeMoved(end) }

    override fun onAttach() {
        ends.addListener(onMoved)
        ends.add(flight)
        observe()
    }

    override fun onDetach() {
        ends.removeListener(onMoved)
        hasFlown = false
        hasLeft = false
        settling = null
        ends.remove(flight)
        flight.home = null
    }

    private fun takeOff() {
        flight.home = null
        flight.land(false)
    }

    override fun onObservedReadsChanged() = observe()

    fun set(flight: MediaFlight, shared: SharedTransitionScope, ends: FlightEnds) {
        this.ends.removeListener(onMoved)
        this.ends.remove(this.flight)
        this.flight = flight
        this.shared = shared
        this.ends = ends
        ends.addListener(onMoved)
        ends.add(flight)
        observe()
    }

    private fun observe() {
        var leaving = false
        var flying = false
        observeReads {
            leaving = flight.isLeaving
            flying = shared.isTransitionActive
        }
        if (!leaving) {
            hasFlown = false
            hasLeft = false
            settling?.cancel()
            settling = null
            takeOff()
            return
        }
        hasFlown = hasFlown || flying
        if (hasFlown && !flying) flight.land(true)
    }

    /** The thumbnail, which draws the flight home, has been placed somewhere. */
    private fun homeMoved(end: FlightEnd) {
        if (!flight.isLeaving || flight.hasEnded || !shared.isTransitionActive) return
        if (!end.isAtRest(shared)) {
            hasLeft = true
            settling?.cancel()
            settling = null
            // A back swipe pulled it out again.
            if (flight.isHeldBySwipe) takeOff()
            return
        }
        if (!hasLeft || settling != null) return
        // A spring may only be passing through: it has to stay there. Placement is no time to copy a video's frame either.
        settling = coroutineScope.launch {
            repeat(SETTLED_FRAMES) { withFrameNanos {} }
            if (flight.isLeaving && !flight.hasEnded && end.isAtRest(shared)) {
                flight.home = end
                flight.land(true)
            }
            settling = null
        }
    }
}

/** The part of the way home that's left when the carried picture starts to fade. */
private const val PICTURE_FADES_FROM = 0.75f

private const val SETTLED_FRAMES = 2
