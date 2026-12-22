package com.jassycliq.orbit.data.source

import dev.zacsweers.metro.Qualifier
import kotlinx.coroutines.flow.StateFlow

/**
 * The scope of one account on a source session, nested in [SourceSessionScope]. Browsing signed out has one too.
 * What an account does lives here (`@SingleIn(ActiveUserScope::class)`): its requests with its own token, its
 * unread count, its read history, favorites and so on. Switching accounts ends it, so nothing one account loaded or
 * stored can turn up in another. What a server's accounts share (the list of them, their tokens, signing in) stays
 * in [SourceSessionScope].
 */
abstract class ActiveUserScope private constructor()

/** What an account's graph is created for: [username] on [source], or browsing it signed out when null. */
data class AccountSession(val source: SourceSession, val username: String?) {
    /** The same for the same account in every run of the app, so saved UI state can be keyed on it. */
    val key: String get() = (source.storageScope ?: source.kind.name.lowercase()) + "@" + username?.lowercase().orEmpty()
}

/** The account session the app is on, for screens to load again (and drop what they show) when it changes. */
interface ActiveAccountSession {
    /** Null until settings and the source's accounts have been read. */
    val current: StateFlow<AccountSession?>
}

/**
 * Marks an account session's own binding of an interface that the app scope also binds (as a router to the active
 * account), like [SessionScoped] does for a source session's.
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
annotation class ActiveUserScoped

/** The account session's `CoroutineScope`, a child of the source session's: it ends when the account changes. */
@Qualifier
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.VALUE_PARAMETER,
)
annotation class ActiveUserCoroutineScope
