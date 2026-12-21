package com.jassycliq.orbit.core.coroutines

internal actual fun logCoroutineError(error: Throwable) {
    System.err.println("Orbit: coroutine failed") // not-ui-text: log line
    error.printStackTrace()
}
