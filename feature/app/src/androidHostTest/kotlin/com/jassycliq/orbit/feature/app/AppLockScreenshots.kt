package com.jassycliq.orbit.feature.app

import androidx.compose.material3.Text
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.applock.AppLockSettings
import com.jassycliq.orbit.data.applock.LockAvailability
import com.jassycliq.orbit.data.applock.LockDelay
import com.jassycliq.orbit.data.applock.LockState
import com.jassycliq.orbit.data.applock.UnlockPrompt
import com.jassycliq.orbit.data.applock.UnlockResult
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import org.robolectric.annotation.Config

/** A lock that stays locked: its prompt is always cancelled. */
private class LockedAppLock : AppLock {
    override val settings = MutableStateFlow(AppLockSettings(enabled = true))
    override val state = MutableStateFlow(LockState.Locked)
    override fun availability() = LockAvailability.Available
    override suspend fun unlock(prompt: UnlockPrompt) = UnlockResult.Cancelled
    override suspend fun setEnabled(enabled: Boolean, prompt: UnlockPrompt) = UnlockResult.Cancelled
    override suspend fun setRequireAfter(delay: LockDelay) = Unit
    override fun expectShortTrip() = Unit
}

class AppLockScreenshots : ScreenshotTest() {
    /** Locked: the screen underneath is covered, with the Unlock button for after a cancelled prompt. */
    @Test
    fun locked() = snapshot("app_lock", content = { AppLockGate(LockedAppLock(), content = { Text("Secret feed") }) })

    @Test
    fun lockedDark() = snapshot("app_lock_dark", dark = true, content = { AppLockGate(LockedAppLock(), content = { Text("Secret feed") }) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun lockedTablet() = snapshot("app_lock_tablet", content = { AppLockGate(LockedAppLock(), content = { Text("Secret feed") }) })
}
