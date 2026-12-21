package com.jassycliq.orbit.data.applock

/**
 * When Orbit locks, as plain state so it can be tested without a device. Times are wall-clock milliseconds,
 * which keep counting while the phone sleeps (a monotonic clock may not).
 */
internal class LockTimer {
    private var hiddenAt: Long? = null
    private var shortTrip = false

    /** The prompt itself can cover Orbit (the PIN screen is its own activity): that isn't leaving. */
    var prompting = false

    fun expectShortTrip() {
        shortTrip = true
    }

    /** Orbit left the screen at [now] while unlocked. */
    fun onHidden(now: Long) {
        if (prompting) return
        if (hiddenAt == null) hiddenAt = now
    }

    /** Orbit is back at [now]; true when it has to lock first. */
    fun onShown(now: Long, settings: AppLockSettings): Boolean {
        val since = hiddenAt ?: return false
        val grace = if (shortTrip) maxOf(settings.requireAfter.millis, SHORT_TRIP_MILLIS) else settings.requireAfter.millis
        hiddenAt = null
        shortTrip = false
        // A clock set backwards while away reads as a long absence rather than none.
        val away = now - since
        return settings.enabled && (away < 0 || away >= grace)
    }

    fun reset() {
        hiddenAt = null
        shortTrip = false
    }

    companion object {
        /** How long an in-app browser tab may stay open before coming back counts as leaving. */
        const val SHORT_TRIP_MILLIS = 5 * 60_000L
    }
}
