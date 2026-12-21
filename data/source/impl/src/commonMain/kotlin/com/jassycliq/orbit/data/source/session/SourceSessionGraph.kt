package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Provides

/**
 * One source session's graph (Metro graph extension of the app graph): what's bound in
 * [SourceSessionScope] for that [SourceSession]. [SourceSessions] makes one per session; the app-scoped routers
 * in this package hand features the active session's instances.
 */
@GraphExtension(SourceSessionScope::class)
interface SourceSessionGraph {
    @SessionScoped val readHistory: ReadHistoryRepository

    @SessionScoped val savedCategories: SavedCategoryRepository

    @SessionScoped val postVisits: PostVisitRepository

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createSourceSessionGraph(@Provides session: SourceSession): SourceSessionGraph
    }
}
