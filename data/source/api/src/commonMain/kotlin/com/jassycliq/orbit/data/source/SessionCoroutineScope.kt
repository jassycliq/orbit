package com.jassycliq.orbit.data.source

import dev.zacsweers.metro.Qualifier

/**
 * Marks a source session's `CoroutineScope`: a child of the app scope that the session graph cancels when it
 * closes (the user switches source or instance). Session-scoped classes launch and `stateIn` here rather than in
 * the app scope, so an inactive session's work stops instead of running for the rest of the process.
 */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.TYPE)
annotation class SessionCoroutineScope
