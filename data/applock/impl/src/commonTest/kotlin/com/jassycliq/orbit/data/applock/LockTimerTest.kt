package com.jassycliq.orbit.data.applock

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LockTimerTest {
    private val immediately = AppLockSettings(enabled = true, requireAfter = LockDelay.Immediately)
    private val oneMinute = AppLockSettings(enabled = true, requireAfter = LockDelay.OneMinute)

    @Test
    fun immediatelyLocksOnAnyReturn() {
        val timer = LockTimer()
        timer.onHidden(1_000)
        assertTrue(timer.onShown(1_001, immediately))
    }

    @Test
    fun delayWaitsUntilItPasses() {
        val timer = LockTimer()
        timer.onHidden(0)
        assertFalse(timer.onShown(59_999, oneMinute))
        timer.onHidden(100_000)
        assertTrue(timer.onShown(160_000, oneMinute))
    }

    @Test
    fun nothingLocksWhileTheLockIsOff() {
        val timer = LockTimer()
        timer.onHidden(0)
        assertFalse(timer.onShown(10 * 60_000, AppLockSettings(enabled = false)))
    }

    @Test
    fun showingWithoutLeavingDoesNotLock() {
        assertFalse(LockTimer().onShown(5_000, immediately))
    }

    @Test
    fun thePromptCoveringOrbitIsNotLeaving() {
        val timer = LockTimer()
        timer.prompting = true
        timer.onHidden(0)
        timer.prompting = false
        assertFalse(timer.onShown(1_000, immediately))
    }

    @Test
    fun aShortTripGetsAGracePeriodOnce() {
        val timer = LockTimer()
        timer.expectShortTrip()
        timer.onHidden(0)
        assertFalse(timer.onShown(60_000, immediately))
        timer.onHidden(70_000)
        assertTrue(timer.onShown(71_000, immediately))
    }

    @Test
    fun aLongShortTripStillLocks() {
        val timer = LockTimer()
        timer.expectShortTrip()
        timer.onHidden(0)
        assertTrue(timer.onShown(LockTimer.SHORT_TRIP_MILLIS, immediately))
    }

    @Test
    fun aClockSetBackwardsLocks() {
        val timer = LockTimer()
        timer.onHidden(100_000)
        assertTrue(timer.onShown(50_000, oneMinute))
    }
}
