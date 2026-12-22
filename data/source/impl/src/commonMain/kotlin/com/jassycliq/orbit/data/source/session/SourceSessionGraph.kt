package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.CommentSortMemoryRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import com.jassycliq.orbit.data.settings.SearchHistoryRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SourceSessionScope
import com.jassycliq.orbit.data.source.SubmitRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.CloseableGraph
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.OnGraphClose
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel

/**
 * One source session's graph (Metro graph extension of the app graph): what's bound in
 * [SourceSessionScope] for that [SourceSession]. [SourceSessions] makes one per session; the app-scoped routers
 * hand features the active session's instances. The source's own repositories come from [SessionSourceBindings],
 * which picks the session's kind out of what each source module contributes.
 *
 * [SourceSessions] closes a session's graph when the user switches away from it. Closing runs [cancelSessionWork],
 * which stops everything the session launched in its [coroutineScope], its DataStore included.
 */
@GraphExtension(SourceSessionScope::class)
interface SourceSessionGraph : CloseableGraph {
    /** What this graph was made for. */
    val session: SourceSession

    /** The session's own scope; [SourceSessions] waits for it to finish after closing the graph. */
    @SessionCoroutineScope val coroutineScope: CoroutineScope

    @SessionScoped val readHistory: ReadHistoryRepository

    @SessionScoped val savedCategories: SavedCategoryRepository

    @SessionScoped val postVisits: PostVisitRepository

    @SessionScoped val communityPrefs: CommunityPrefsRepository

    @SessionScoped val commentSorts: CommentSortMemoryRepository

    @SessionScoped val searchHistory: SearchHistoryRepository

    @SessionScoped val content: ContentRepository

    @SessionScoped val inbox: InboxRepository

    @SessionScoped val submit: SubmitRepository

    @SessionScoped val auth: AuthRepository

    @OnGraphClose
    fun cancelSessionWork(@SessionCoroutineScope scope: CoroutineScope) {
        scope.cancel()
    }

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createSourceSessionGraph(@Provides session: SourceSession): SourceSessionGraph
    }
}
