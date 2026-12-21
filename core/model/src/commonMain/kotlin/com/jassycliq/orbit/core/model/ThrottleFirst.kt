package com.jassycliq.orbit.core.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * throttleFirst for user actions: the first call runs at once, and every call in the following [window]
 * is dropped. A double tap on Send, Open or a tab therefore acts once instead of twice. Unlike a debounce
 * nothing waits, so a single tap still feels instant.
 *
 * Not thread-safe: one gate belongs to one control and is only touched from the UI thread.
 */
class ThrottleFirst(
    private val window: Duration = DEFAULT_WINDOW,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private var lastPass: TimeMark? = null

    /** True (and starts a new window) when an action may run now; false while the last window is open. */
    fun tryPass(): Boolean {
        val last = lastPass
        if (last != null && last.elapsedNow() < window) return false
        lastPass = timeSource.markNow()
        return true
    }

    /** Runs [action] unless it falls inside the window of the last one that ran. */
    inline operator fun invoke(action: () -> Unit) {
        if (tryPass()) action()
    }

    companion object {
        /** Long enough to swallow an accidental double tap, short enough not to drop a deliberate second one. */
        val DEFAULT_WINDOW: Duration = 400.milliseconds
    }
}
