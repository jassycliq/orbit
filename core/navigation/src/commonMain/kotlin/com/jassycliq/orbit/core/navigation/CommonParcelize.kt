package com.jassycliq.orbit.core.navigation

/**
 * Multiplatform stand-in for `@Parcelize` (Kotlin 2.0+ official setup): registered as the parcelize
 * `additionalAnnotation` on the Android target by the `orbit.screen` convention plugin. Inert elsewhere.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class CommonParcelize
