package com.jassycliq.orbit.core.coroutines

import android.util.Log

internal actual fun logCoroutineError(error: Throwable) {
    Log.e("Orbit", "Coroutine failed", error) // not-ui-text: log tag
}
