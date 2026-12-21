package com.jassycliq.orbit.core.coroutines

import dev.zacsweers.metro.Qualifier

/**
 * Marks the app-lifetime `CoroutineScope` (a SupervisorJob on [OrbitDispatchers.default] with
 * [CoroutineErrors.handler]): work that must outlive any screen, such as token refresh or a settings migration.
 * A failure there is logged and doesn't cancel the scope's other work.
 */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.TYPE)
annotation class AppCoroutineScope
