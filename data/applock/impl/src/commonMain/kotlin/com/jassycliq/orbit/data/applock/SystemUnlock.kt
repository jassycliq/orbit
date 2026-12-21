package com.jassycliq.orbit.data.applock

import kotlinx.coroutines.flow.StateFlow

/** The platform's unlock prompt (Android's BiometricPrompt), bound per platform. */
internal interface SystemUnlock {
    fun availability(): LockAvailability

    suspend fun authenticate(prompt: UnlockPrompt): UnlockResult
}

/** Whether any of Orbit's windows is on screen, and its Recents preview. Bound per platform. */
internal interface AppWindows {
    val visible: StateFlow<Boolean>

    /** Keeps the system's app-switcher snapshot of Orbit blank while [hide] is true. */
    fun hidePreviews(hide: Boolean)
}
