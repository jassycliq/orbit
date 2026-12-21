package com.jassycliq.orbit.core.coroutines

import kotlin.coroutines.cancellation.CancellationException

/**
 * `runCatching` for suspend calls whose failure is an expected outcome (an optional lookup, a poll that tries
 * again next tick). Unlike `runCatching` it rethrows [CancellationException], so a cancelled screen stops.
 */
suspend inline fun <T> runSuspendCatching(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(error)
}
