package com.jassycliq.orbit.core.model

import kotlin.math.abs
import kotlin.math.sign

/**
 * Boundary friction ("rubber-banding"): how far something moves when it's dragged [overshoot] past a limit.
 * It starts at [resistance] of the finger's speed and slows down as it nears [maxTravel], which it never
 * reaches, so a hard pull meets more and more resistance instead of a wall. The sign of [overshoot] is kept.
 */
fun rubberBand(overshoot: Float, maxTravel: Float, resistance: Float = 0.2f): Float {
    if (overshoot == 0f || maxTravel <= 0f) return 0f
    val distance = abs(overshoot)
    val travel = maxTravel * (1f - 1f / (distance * resistance / maxTravel + 1f))
    return travel * sign(overshoot)
}

/**
 * Pinch-zoom limits with friction past them: a pinch may go [underTravel] below [min] and [overTravel] above
 * [max], with resistance, and [settle] says where to spring back to on release.
 */
data class ZoomLimits(
    val min: Float = 1f,
    val max: Float = 5f,
    val underTravel: Float = 0.2f,
    val overTravel: Float = 0.5f,
    val resistance: Float = 0.5f,
) {
    /** The scale to show for the finger's unresisted [raw] scale. */
    fun resist(raw: Float): Float = when {
        raw < min -> min - rubberBand(min - raw, underTravel, resistance)
        raw > max -> max + rubberBand(raw - max, overTravel, resistance)
        else -> raw
    }

    /** Where [scale] springs back to once the fingers lift: the nearest limit, or null when it's inside them. */
    fun settle(scale: Float): Float? = when {
        scale < min -> min
        scale > max -> max
        else -> null
    }
}

/**
 * For a long list jump from [current] to [target]: the row to snap to first, so the animated part only covers
 * the last [lead] rows and lands quickly whatever the distance. Null when [target] is within [nearRows] and
 * the whole way can animate.
 */
fun jumpSnapIndex(current: Int, target: Int, nearRows: Int = 5, lead: Int = 2): Int? {
    val distance = target - current
    if (abs(distance) <= nearRows) return null
    return (if (distance > 0) target - lead else target + lead).coerceAtLeast(0)
}
