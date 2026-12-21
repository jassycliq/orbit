package com.jassycliq.orbit.data.applock

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Apollo's Passcode lock, with the platform's own unlock (fingerprint, face, or the screen lock's PIN or
 * pattern) instead of a passcode Orbit would have to store. While the lock is on, Orbit locks at launch and
 * whenever it comes back after being away longer than [AppLockSettings.requireAfter], and the system's
 * Recents preview of Orbit stays hidden.
 */
interface AppLock {
    val settings: Flow<AppLockSettings>

    /** Whether the app's content may show right now. */
    val state: StateFlow<LockState>

    /** Whether this device can lock Orbit; checked each time, since the user can set up a screen lock later. */
    fun availability(): LockAvailability

    /** Shows the system unlock prompt; [LockState.Unlocked] follows a [UnlockResult.Unlocked]. */
    suspend fun unlock(prompt: UnlockPrompt): UnlockResult

    /**
     * Turns the lock on or off. Either way the user proves they can unlock first, so nobody holding an
     * unlocked phone can switch it off, and nobody turns on a lock they can't open. Nothing changes unless the
     * result is [UnlockResult.Unlocked].
     */
    suspend fun setEnabled(enabled: Boolean, prompt: UnlockPrompt): UnlockResult

    /** Apollo's "Require Passcode": how long Orbit may be away before it locks again. */
    suspend fun setRequireAfter(delay: LockDelay)

    /**
     * The next time Orbit leaves the screen it's for a short trip it started itself (an in-app browser tab), so
     * coming back within a few minutes doesn't count as leaving, even with [LockDelay.Immediately].
     */
    fun expectShortTrip()
}

data class AppLockSettings(
    val enabled: Boolean = false,
    val requireAfter: LockDelay = LockDelay.Immediately,
)

/** Apollo's "Require Passcode" choices. */
enum class LockDelay(val millis: Long) {
    Immediately(0),
    OneMinute(60_000),
    FiveMinutes(5 * 60_000),
    FifteenMinutes(15 * 60_000),
    OneHour(60 * 60_000),
}

enum class LockState {
    /** The lock's settings haven't loaded yet, so nothing shows (avoids a flash of content at launch). */
    Checking,
    Locked,
    Unlocked,
}

enum class LockAvailability {
    Available,

    /** The device could, but has no screen lock or biometrics set up. */
    NotSetUp,

    /** No system unlock prompt here (desktop, or Android older than 10). */
    Unsupported,
}

enum class UnlockResult { Unlocked, Cancelled, Failed, Unavailable }

/** The words on the system prompt; callers pass them in so they come from string resources. */
data class UnlockPrompt(val title: String, val subtitle: String? = null)
