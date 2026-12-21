package com.jassycliq.orbit.core.coroutines

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import dev.zacsweers.metro.Inject

/** Injected into presenters in place of `rememberCoroutineScope()`; see [PresenterScope]. */
@Inject
class PresenterScopes(
    val dispatchers: OrbitDispatchers,
    private val errors: CoroutineErrors,
) {
    /**
     * A [PresenterScope] for the calling presenter, cancelled when it leaves composition. [onError] runs (in the
     * scope) for any failure a call doesn't handle itself; it's typically where the screen sets its message.
     */
    @Composable
    fun rememberScope(onError: suspend (Throwable) -> Unit = {}): PresenterScope {
        val latestOnError by rememberUpdatedState(onError)
        val scope = remember(this) { PresenterScope(dispatchers, errors) { latestOnError(it) } }
        DisposableEffect(scope) { onDispose { scope.close() } }
        return scope
    }

    companion object {
        /** Everything on one dispatcher (e.g. a test's `UnconfinedTestDispatcher`). */
        fun forTest(dispatchers: OrbitDispatchers): PresenterScopes = PresenterScopes(dispatchers, CoroutineErrors())
    }
}
