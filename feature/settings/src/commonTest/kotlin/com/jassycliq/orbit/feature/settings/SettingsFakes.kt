package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.mediacache.MediaStore
import com.jassycliq.orbit.data.update.AppUpdater
import com.jassycliq.orbit.data.update.UpdateCheck
import com.jassycliq.orbit.data.update.UpdateState
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CompletableDeferred
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.applock.AppLockSettings
import com.jassycliq.orbit.data.applock.LockAvailability
import com.jassycliq.orbit.data.applock.LockDelay
import com.jassycliq.orbit.data.applock.LockState
import com.jassycliq.orbit.data.applock.UnlockPrompt
import com.jassycliq.orbit.data.applock.UnlockResult
import kotlinx.coroutines.flow.MutableStateFlow

/** An app lock whose prompt answers [result]. */
@Inject
@SingleIn(AppScope::class)
internal class FakeAppLock : AppLock {
    var availability = LockAvailability.Available
    var result = UnlockResult.Unlocked
    override val settings = MutableStateFlow(AppLockSettings())
    override val state = MutableStateFlow(LockState.Unlocked)
    val prompts = mutableListOf<UnlockPrompt>()

    override fun availability() = availability

    override suspend fun unlock(prompt: UnlockPrompt): UnlockResult {
        prompts += prompt
        return result
    }

    override suspend fun setEnabled(enabled: Boolean, prompt: UnlockPrompt): UnlockResult {
        prompts += prompt
        if (result == UnlockResult.Unlocked) settings.value = settings.value.copy(enabled = enabled)
        return result
    }

    override suspend fun setRequireAfter(delay: LockDelay) {
        settings.value = settings.value.copy(requireAfter = delay)
    }

    override fun expectShortTrip() = Unit
}

@Inject
@SingleIn(AppScope::class)
internal class FakeMediaStore : MediaStore {
    var used = 0L
    var clears = 0
    override fun usedBytes(): Long = used
    override fun clear() {
        clears++
        used = 0
    }
}

@Inject
@SingleIn(AppScope::class)
internal class FakeUpdater : AppUpdater {
    val result = CompletableDeferred<UpdateCheck>()
    var checks = 0
    override val state = MutableStateFlow<UpdateState>(UpdateState.Idle)

    /** Null, the default, is a build that can't update itself. */
    override var installedVersion: String? = null

    override fun checkOnLaunch() = Unit
    override suspend fun checkNow(): UpdateCheck {
        checks++
        return result.await()
    }
    override fun install() = Unit
    override fun dismiss() = Unit
}
