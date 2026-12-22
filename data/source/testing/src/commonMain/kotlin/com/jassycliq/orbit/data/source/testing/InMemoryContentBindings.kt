package com.jassycliq.orbit.data.source.testing

import com.jassycliq.orbit.data.source.ContentCache
import com.jassycliq.orbit.data.source.ContentRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.ContributesTo

/** Hands every AppScope test graph the in-memory source, keeping its concrete type available to the test. */
@ContributesTo(AppScope::class)
@BindingContainer
interface InMemoryContentBindings {
    @Binds val InMemoryContentRepository.bindContent: ContentRepository

    @Binds val InMemoryContentCache.bindCache: ContentCache
}
