package com.jassycliq.orbit.core.model

enum class VoteDirection(val apiValue: Int) {
    Up(1),
    None(0),
    Down(-1),
    ;

    /** Tapping the same arrow again clears the vote (Apollo's toggle behavior). */
    fun toggled(target: VoteDirection): VoteDirection = if (this == target) None else target

    /** Score delta when moving from this vote to [next]. */
    fun scoreDeltaTo(next: VoteDirection): Int = next.apiValue - apiValue
}
