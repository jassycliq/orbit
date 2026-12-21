package com.jassycliq.orbit.core.coroutines

import kotlinx.coroutines.CoroutineDispatcher

/**
 * The dispatchers Orbit runs on, injected instead of read from `Dispatchers` so tests can swap in a test
 * dispatcher. [main] is where presenters keep their state; [io] is for blocking file and network calls;
 * [default] for CPU work (parsing, crypto).
 */
class OrbitDispatchers(
    val main: CoroutineDispatcher,
    val io: CoroutineDispatcher,
    val default: CoroutineDispatcher,
) {
    companion object {
        /** Runs everything on [dispatcher]; for tests. */
        fun single(dispatcher: CoroutineDispatcher): OrbitDispatchers = OrbitDispatchers(dispatcher, dispatcher, dispatcher)
    }
}
