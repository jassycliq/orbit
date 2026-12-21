package com.jassycliq.orbit.core.coroutines

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import com.slack.circuit.retained.rememberRetained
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

    /**
     * [LaunchedEffect] for work that should happen once per set of [keys] in the screen's life, such as loading
     * its content or recording a visit. A screen leaves composition while it sits under another one (the media
     * viewer, the composer, another tab), and a plain effect runs again when it comes back: the screen reloads,
     * shows its loading state and loses its scroll position. This one remembers, in retained state, the keys it
     * last finished with and skips the block when they haven't changed. A run that failed or was cut short isn't
     * recorded, so it runs again on the way back. Put a refresh counter in [keys] to load again on purpose.
     */
    @Composable
    fun LaunchedRetainedEffect(
        vararg keys: Any?,
        onError: (suspend (Throwable) -> Unit)? = null,
        block: suspend CoroutineScope.() -> Unit,
    ) {
        val finished = rememberRetained { FinishedKeys() }
        val current = keys.toList()
        LaunchedEffect(*keys, onError = onError) {
            if (finished.keys == current) return@LaunchedEffect
            block()
            finished.keys = current
        }
    }

    internal fun close() = cancel()
}

/** The keys a [PresenterScope.LaunchedRetainedEffect] last ran to the end with. */
private class FinishedKeys {
    var keys: List<Any?>? = null
}
