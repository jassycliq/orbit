package com.jassycliq.orbit.core.coroutines

import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job

/**
 * A scope for work that belongs to something shorter-lived than this scope, such as a DI graph extension.
 * Its SupervisorJob is a child of this scope's job, so it keeps this scope's dispatcher and error handler and
 * ends with it, and cancelling it stops only its own work. Its owner cancels it when that thing goes away
 * (a source session graph does it in `@OnGraphClose`). Build one in a DI provider, not ad hoc.
 */
fun CoroutineScope.childScope(context: CoroutineContext = EmptyCoroutineContext): CoroutineScope =
    CoroutineScope(coroutineContext + SupervisorJob(coroutineContext.job) + context)
