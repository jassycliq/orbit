package com.jassycliq.orbit.core.model

/**
 * Apollo's "Long Swipe Trigger Point" (default Normal): how far a row has to be dragged before the long
 * swipe action replaces the short one.
 */
enum class LongSwipeTrigger(val label: String, private val fraction: Float, private val capDp: Float) {
    Short("Short", 0.4f, 160f),
    Normal("Normal", 0.5f, 220f),
    Far("Far", 0.6f, 300f),
    ;

    /**
     * The long-swipe distance in dp for a row [rowWidthDp] wide: a share of the row, at least twice the
     * short swipe ([shortDp]) so the two stay apart, and never past a cap. The cap keeps a long swipe in
     * reach of one thumb on tablets, where a full-width row would otherwise need a 400dp+ drag.
     */
    fun distanceDp(rowWidthDp: Float, shortDp: Float): Float =
        (rowWidthDp * fraction).coerceIn(shortDp * 2, maxOf(shortDp * 2, capDp))
}
