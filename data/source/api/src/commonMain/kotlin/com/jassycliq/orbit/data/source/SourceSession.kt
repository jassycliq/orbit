package com.jassycliq.orbit.data.source

import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.SourceKind
import dev.zacsweers.metro.Qualifier

/**
 * The scope of one source session: the source the user picked and, for Lemmy, the instance. Everything bound
 * in it (`@SingleIn(SourceSessionScope::class)`) lives as long as that session's graph, so per-source state
 * such as read history or saved categories never mixes between Reddit, Lemmy and different Lemmy instances.
 */
abstract class SourceSessionScope private constructor()

/** What a session graph is created for. Sessions are equal when their stored data is the same. */
data class SourceSession(
    val kind: SourceKind,
    /** [ApiCredentials.storageScope]: null for Reddit (the app's original store), `lemmy@host` for Lemmy. */
    val storageScope: String?,
) {
    companion object {
        fun of(credentials: ApiCredentials): SourceSession = SourceSession(credentials.source, credentials.storageScope)
    }
}

/**
 * Marks a session's own binding of an interface that the app scope also binds (as a router to the active
 * session). Session code injects `@SessionScoped X`; features keep injecting plain `X`.
 */
@Qualifier
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.TYPE,
)
annotation class SessionScoped
