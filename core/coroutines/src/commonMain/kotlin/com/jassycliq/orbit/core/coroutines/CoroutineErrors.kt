package com.jassycliq.orbit.core.coroutines

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineExceptionHandler

/**
 * Where coroutine failures that nobody handled end up. Every DI-provided scope installs [handler], so an
 * exception in a launched job is logged here instead of crashing the app, and the scope keeps running.
 */
@SingleIn(AppScope::class)
@Inject
class CoroutineErrors {
    val handler: CoroutineExceptionHandler = CoroutineExceptionHandler { _, error -> report(error) }

    fun report(error: Throwable) = logCoroutineError(error)
}

internal expect fun logCoroutineError(error: Throwable)
