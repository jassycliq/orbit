package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

/**
 * The selected marker shared by [OrbitChoiceGroup], [OrbitScrollingChoiceGroup] and [OrbitTabRow]: where each
 * option sits, and the marker's two edges, which animate separately so the marker stretches toward the new
 * option (leading edge first, trailing edge catching up). [phase] and [swing] drive the choice group's
 * squiggle ripple and stay at rest when a move passes no wiggle spec.
 *
 * Every move starts from where the edges are now, with their current velocity, so a tap mid-flight redirects
 * the marker instead of restarting it.
 */
@Stable
internal class SlidingIndicator(count: Int) {
    private val starts = mutableStateListOf(*Array(count) { -1f })
    private val widths = mutableStateListOf(*Array(count) { 0f })
    val left = Animatable(0f)
    val right = Animatable(0f)
    val phase = Animatable(0f)
    val swing = Animatable(1f)
    private var placedOnce = false

    val measured: Boolean get() = widths.isNotEmpty() && widths.all { it > 0f }
    val total: Float get() = starts.last() + widths.last()
    val seams: List<Float> get() = starts.drop(1)

    /** Records option [index] at [x] (from the start of the row) with [width], both in pixels. */
    fun place(index: Int, x: Float, width: Float) {
        if (index !in starts.indices) return
        starts[index] = x
        widths[index] = width
    }

    suspend fun moveTo(
        index: Int,
        lead: AnimationSpec<Float>,
        trail: AnimationSpec<Float>,
        wiggle: AnimationSpec<Float>? = null,
    ) = coroutineScope {
        val newLeft = starts[index]
        val newRight = starts[index] + widths[index]
        if (!placedOnce) {
            placedOnce = true
            left.snapTo(newLeft)
            right.snapTo(newRight)
            return@coroutineScope
        }
        val goingRight = newLeft > left.value
        launch { (if (goingRight) right else left).animateTo(if (goingRight) newRight else newLeft, lead) }
        launch { (if (goingRight) left else right).animateTo(if (goingRight) newLeft else newRight, trail) }
        if (wiggle != null) {
            launch { phase.animateTo(phase.value + (if (goingRight) 1f else -1f), wiggle) }
            launch {
                swing.snapTo(WiggleSwing)
                swing.animateTo(1f, wiggle)
            }
        }
    }

    /**
     * Scrolls [scroll] so option [index] sits in the middle of the viewport where it can (the row's ends
     * stay put). The first call jumps, later ones glide on [spec].
     */
    suspend fun reveal(index: Int, scroll: ScrollState, offset: Float, spec: AnimationSpec<Float>, animate: Boolean) {
        val viewport = scroll.viewportSize
        if (viewport <= 0 || index !in starts.indices) return
        val center = offset + starts[index] + widths[index] / 2
        val target = (center - viewport / 2f).toInt().coerceIn(0, scroll.maxValue)
        if (animate) scroll.animateScrollTo(target, spec) else scroll.scrollTo(target)
    }

    /** How much of option [index] the marker covers (0..1), which tints its label. */
    fun coverage(index: Int, selected: Boolean): Float {
        if (!measured || index !in widths.indices || widths[index] <= 0f) return if (selected) 1f else 0f
        val start = starts[index]
        val end = start + widths[index]
        return ((min(end, right.value) - max(start, left.value)) / widths[index]).coerceIn(0f, 1f)
    }
}

/** A tap makes the squiggles swing this much wider, then they settle back. */
private const val WiggleSwing = 1.8f
