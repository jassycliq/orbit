package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.rememberTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A navigation transition that can be turned around at any moment: a screen or overlay still on its way in
 * leaves from where it is, as soon as it's dismissed. Every nav decoration that a finger can drive runs on
 * one ([rememberInterruptibleTransition]).
 *
 * It wraps Compose's [SeekableTransitionState], which on its own finishes what was running first:
 * - `seekTo` only returns once the interrupted animation has ended, so a back swipe that awaited it for each
 *   step (and then for the pop) sat still until the opening was over. Here a gesture only records where the
 *   finger is ([seekTo]), and one coroutine follows the latest position.
 * - The interrupted animation keeps running underneath the new one, so a screen dismissed half way in kept
 *   coming in. Turning back holds it where it was instead, and the way back starts there, with the speed it
 *   had.
 */
@Stable
class InterruptibleTransition<S> internal constructor(initial: S) {
    private val state = SeekableTransitionState(initial)
    private var finger by mutableStateOf<Finger<S>?>(null)
    private val gestureState = mutableStateOf(false)

    /** Heading back to the state it was leaving: what was running is held still (see [HeldClock]). */
    private var turnedBack = false

    lateinit var transition: Transition<S>
        private set

    /** True from a gesture's first step until the transition has settled after it; for [LocalNavigationGesture]. */
    val gesture: State<Boolean> get() = gestureState

    /**
     * The finger is [fraction] of the way to [target]. To finish the gesture there, navigate; the transition
     * runs on from the finger once the navigator's state arrives. To give up, [release].
     */
    fun seekTo(fraction: Float, target: S) {
        gestureState.value = true
        finger = Finger(fraction.coerceIn(0f, 1f), target)
    }

    /** The finger let go without navigating: back to the current state. */
    fun release() {
        finger = null
    }

    @Composable
    internal fun Run(current: S, label: String, settle: FiniteAnimationSpec<Float>) {
        transition = rememberTransition(state, label)
        LaunchedEffect(current) {
            // A finished gesture's last position belongs to the state it navigated away from.
            finger = null
            snapshotFlow { finger }.collectLatest { at ->
                if (at != null) {
                    head(at.target)
                    if (turnedBack) withContext(HeldClock) { state.seekTo(at.fraction, at.target) } else state.seekTo(at.fraction, at.target)
                } else {
                    head(current)
                    val spec = settle.takeIf { gestureState.value }
                    if (turnedBack) turnBack(current, spec) else state.animateTo(current, spec)
                    turnedBack = false
                    gestureState.value = false
                }
            }
        }
    }

    private fun head(target: S) {
        if (target != state.targetState) turnedBack = target == state.currentState
    }

    /**
     * Runs back to [target] with the interrupted animation held: on [settle] from where a finger left it, or
     * on each animation's own spec.
     */
    private suspend fun turnBack(target: S, settle: FiniteAnimationSpec<Float>?) {
        val scale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        if (scale > 0f) {
            coroutineScope {
                // Each seek replaces the one before, which waits on the held clock.
                fun seek(fraction: Float) = launch(HeldClock, start = CoroutineStart.UNDISPATCHED) { state.seekTo(fraction, target) }
                val from = if (state.targetState == target) state.fraction else 0f
                var last = seek(from)
                if (settle != null) {
                    animate(from, 1f, animationSpec = settle) { value, _ -> last = seek(value.coerceIn(0f, 1f)) }
                } else {
                    playOut { last = seek(it) }
                }
                last.cancel()
            }
        }
        state.snapTo(target)
    }

    /** Plays the transition in real time. Its length can change on the way (a flight whose landing moves). */
    private suspend fun playOut(seek: (Float) -> Unit) {
        val scale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        var played = 0L
        var idleFrames = 0
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val total = transition.totalDurationNanos
            // Zero until the new target has been composed.
            if (total > 0L) played += ((now - last) / scale.toDouble()).toLong() else idleFrames++
            last = now
            if (idleFrames > MAX_IDLE_FRAMES || (total > 0L && played >= total)) return
            if (total > 0L) seek(played.toFloat() / total)
        }
    }

    private class Finger<S>(val fraction: Float, val target: S)

    private companion object {
        const val MAX_IDLE_FRAMES = 5
    }
}

/** Never ticks. `seekTo` advances an interrupted animation on its caller's frame clock; on this one it stays put. */
private object HeldClock : MonotonicFrameClock {
    override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R = awaitCancellation()
}

/**
 * An [InterruptibleTransition] that runs to [current] whenever it changes; [settle] finishes what a finger
 * started. [label] names it in the animation tooling.
 */
@Composable
fun <S> rememberInterruptibleTransition(current: S, label: String, settle: FiniteAnimationSpec<Float>): InterruptibleTransition<S> {
    val interruptible = remember { InterruptibleTransition(current) }
    interruptible.Run(current, label, settle)
    return interruptible
}
