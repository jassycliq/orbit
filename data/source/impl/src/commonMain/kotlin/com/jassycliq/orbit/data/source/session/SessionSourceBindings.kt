package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.ActiveUserScoped
import com.jassycliq.orbit.data.source.ContentCache
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SourceSessionScope
import com.jassycliq.orbit.data.source.SubmitRepository
import com.jassycliq.orbit.data.source.cache.AccountContentCache
import com.jassycliq.orbit.data.source.cache.CachingContentRepository
import com.jassycliq.orbit.data.source.cache.CachingInboxRepository
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provider
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * A session's own sign-in: each source module contributes its implementation into
 * `Map<SourceKind, …>` in [SourceSessionScope] with `@SourceKey`, and the session takes the one for its kind.
 * The map holds providers, so a Lemmy session never builds Reddit's implementations and the other way round.
 */
@ContributesTo(SourceSessionScope::class)
@BindingContainer
object SessionSourceBindings {
    @Provides
    @SessionScoped
    fun auth(session: SourceSession, sources: Map<SourceKind, Provider<AuthRepository>>): AuthRepository =
        sources.pick(session.kind)()
}

/**
 * The same for what an account does; these are its own, so they carry its token and end with it. What they load is kept
 * in the account's [ContentCache], the same way for every source.
 */
@ContributesTo(ActiveUserScope::class)
@BindingContainer
object AccountSourceBindings {
    @Provides
    @ActiveUserScoped
    fun cache(cache: AccountContentCache): ContentCache = cache

    @Provides
    @SingleIn(ActiveUserScope::class)
    @ActiveUserScoped
    fun content(session: SourceSession, sources: Map<SourceKind, Provider<ContentRepository>>, cache: AccountContentCache): ContentRepository =
        CachingContentRepository(sources.pick(session.kind)(), cache)

    @Provides
    @SingleIn(ActiveUserScope::class)
    @ActiveUserScoped
    fun inbox(session: SourceSession, sources: Map<SourceKind, Provider<InboxRepository>>, cache: AccountContentCache): InboxRepository =
        CachingInboxRepository(sources.pick(session.kind)(), cache)

    @Provides
    @ActiveUserScoped
    fun submit(session: SourceSession, sources: Map<SourceKind, Provider<SubmitRepository>>): SubmitRepository =
        sources.pick(session.kind)()
}

/** The implementation for [kind]; a source picked without one in the graph is a wiring bug. */
internal fun <R> Map<SourceKind, R>.pick(kind: SourceKind): R =
    get(kind) ?: error("No implementation for $kind: add its :data module to the app")
