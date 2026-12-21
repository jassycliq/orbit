package com.jassycliq.orbit.core.coroutines

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob

/** Contributed straight into the AppGraph, so the composition root doesn't list it. */
@ContributesTo(AppScope::class)
@BindingContainer
object CoroutinesBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun dispatchers(): OrbitDispatchers = OrbitDispatchers(main = Dispatchers.Main, io = Dispatchers.IO, default = Dispatchers.Default)

    @Provides
    @SingleIn(AppScope::class)
    @AppCoroutineScope
    fun appScope(dispatchers: OrbitDispatchers, errors: CoroutineErrors): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatchers.default + errors.handler)
}
