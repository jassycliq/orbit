package com.jassycliq.orbit.core.coroutines

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch as launchJob

/**
 * A presenter's coroutine scope, made by [PresenterScopes.rememberScope] and cancelled when the presenter
 * leaves composition. A failed job doesn't cancel its siblings and never crashes the app: it's logged through
 * [CoroutineErrors] and handed to the screen's `onError` (usually "show it as a snackbar message"), so
 * presenters don't need try/catch. Pass `onError` to [launch] or [LaunchedEffect] when one call needs its own
 * handling, such as rolling back an optimistic edit or showing a load error in place.
 */
@Stable
class PresenterScope internal constructor(
    dispatchers: OrbitDispatchers,
    private val errors: CoroutineErrors,
    private val onError: suspend (Throwable) -> Unit,
) : CoroutineScope {
    private val job = SupervisorJob()
    private val handler = CoroutineExceptionHandler { _, error ->
        errors.report(error)
        // A failing onError is only logged, so it can't loop back into itself.
        launchJob(errors.handler) { onError(error) }
    }

    override val coroutineContext: CoroutineContext = dispatchers.main + job + handler

    /**
     * Launches [block]. If it throws, [onError] gets the exception when given; otherwise the screen's
     * handler does. Cancellation is never treated as a failure.
     */
    fun launch(
        onError: (suspend (Throwable) -> Unit)? = null,
        block: suspend CoroutineScope.() -> Unit,
    ): Job = if (onError == null) {
        launchJob(block = block)
    } else {
        launchJob {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errors.report(error)
                onError(error)
            }
        }
    }

    /**
     * Like Compose's `LaunchedEffect`, but the job runs in this scope, so its failures reach [onError] (or the
     * screen's handler) instead of crashing the composition. Restarts when [keys] change.
     */
    @Composable
    fun LaunchedEffect(
        vararg keys: Any?,
        onError: (suspend (Throwable) -> Unit)? = null,
        block: suspend CoroutineScope.() -> Unit,
    ) {
        DisposableEffect(this, *keys) {
            val effect = launch(onError, block)
            onDispose { effect.cancel() }
        }
    }

    internal fun close() = cancel()
}
