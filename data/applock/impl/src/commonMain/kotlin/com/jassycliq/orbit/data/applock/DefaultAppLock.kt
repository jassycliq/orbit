package com.jassycliq.orbit.data.applock

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * The app lock: settings live in the app's DataStore, [SystemUnlock] shows the prompt and [AppWindows] says when
 * Orbit leaves and returns. Locks at launch when on, then per [LockTimer].
 */
@OptIn(ExperimentalTime::class)
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class DefaultAppLock(
    private val dataStore: DataStore<Preferences>,
    private val system: SystemUnlock,
    private val windows: AppWindows,
    @AppCoroutineScope scope: CoroutineScope,
    private val dispatchers: OrbitDispatchers,
) : AppLock {
    private val timer = LockTimer()
    private val current = MutableStateFlow(LockState.Checking)
    override val state: StateFlow<LockState> = current.asStateFlow()

    override val settings: Flow<AppLockSettings> = dataStore.data.map { prefs ->
        AppLockSettings(
            enabled = prefs[ENABLED] ?: false,
            requireAfter = LockDelay.entries.firstOrNull { it.name == prefs[REQUIRE_AFTER] } ?: LockDelay.Immediately,
        )
    }.distinctUntilChanged()

    init {
        scope.launch {
            // Launch: locked if the lock is on (and the device can still unlock), otherwise open.
            val initial = settings.first()
            current.value = if (initial.enabled && system.availability() == LockAvailability.Available) LockState.Locked else LockState.Unlocked
            settings.collect { now ->
                windows.hidePreviews(now.enabled)
                if (!now.enabled) {
                    timer.reset()
                    current.value = LockState.Unlocked
                }
            }
        }
        // On main, like the prompt calls, so the timer is only ever touched from one thread. Skipped where the
        // platform can't lock at all (desktop), which also has no main dispatcher in tests.
        scope.launch {
            if (system.availability() == LockAvailability.Unsupported) return@launch
            withContext(dispatchers.main) { watchVisibility() }
        }
    }

    private suspend fun watchVisibility() {
        windows.visible.collect { visible ->
            val now = Clock.System.now().toEpochMilliseconds()
            if (!visible) {
                if (current.value == LockState.Unlocked) timer.onHidden(now)
            } else if (timer.onShown(now, settings.first()) && system.availability() == LockAvailability.Available) {
                current.update { if (it == LockState.Unlocked) LockState.Locked else it }
            }
        }
    }

    override fun availability(): LockAvailability = system.availability()

    override suspend fun unlock(prompt: UnlockPrompt): UnlockResult {
        val result = prompted(prompt)
        if (result == UnlockResult.Unlocked) current.value = LockState.Unlocked
        return result
    }

    override suspend fun setEnabled(enabled: Boolean, prompt: UnlockPrompt): UnlockResult {
        val result = prompted(prompt)
        if (result == UnlockResult.Unlocked) dataStore.edit { it[ENABLED] = enabled }
        return result
    }

    override suspend fun setRequireAfter(delay: LockDelay) {
        dataStore.edit { it[REQUIRE_AFTER] = delay.name }
    }

    override fun expectShortTrip() = timer.expectShortTrip()

    private suspend fun prompted(prompt: UnlockPrompt): UnlockResult = withContext(dispatchers.main) {
        if (system.availability() != LockAvailability.Available) return@withContext UnlockResult.Unavailable
        timer.prompting = true
        try {
            system.authenticate(prompt)
        } finally {
            timer.prompting = false
        }
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("app_lock_enabled")
        val REQUIRE_AFTER = stringPreferencesKey("app_lock_require_after")
    }
}
