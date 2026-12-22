package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.settings.CommentSortMemoryRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import com.jassycliq.orbit.data.settings.SearchHistoryRepository
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.ActiveUserCoroutineScope
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.ActiveUserScoped
import com.jassycliq.orbit.data.source.ContentCache
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.SessionScoped
import com.jassycliq.orbit.data.source.SourceSessionScope
import com.jassycliq.orbit.data.source.SubmitRepository
import dev.zacsweers.metro.CloseableGraph
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.OnGraphClose
import dev.zacsweers.metro.Provides
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel

/**
 * One account's graph, an extension of its server's [SourceSessionGraph]: what's bound in [ActiveUserScope].
 * [AccountSessions] makes one for the account in use and closes it when another takes over, which stops everything
 * the account launched and releases its DataStore file.
 */
@GraphExtension(ActiveUserScope::class)
interface AccountSessionGraph : CloseableGraph {
    /** What this graph was made for. */
    val account: AccountSession

    /** The account's own scope; [AccountSessions] waits for it to finish after closing the graph. */
    @ActiveUserCoroutineScope val coroutineScope: CoroutineScope

    @ActiveUserScoped val readHistory: ReadHistoryRepository

    @ActiveUserScoped val savedCategories: SavedCategoryRepository

    @ActiveUserScoped val postVisits: PostVisitRepository

    @ActiveUserScoped val communityPrefs: CommunityPrefsRepository

    @ActiveUserScoped val commentSorts: CommentSortMemoryRepository

    @ActiveUserScoped val searchHistory: SearchHistoryRepository

    @ActiveUserScoped val content: ContentRepository

    /** What [content] and [inbox] loaded for this account, in memory and on disk. */
    @ActiveUserScoped val cache: ContentCache

    @ActiveUserScoped val inbox: InboxRepository

    @ActiveUserScoped val submit: SubmitRepository

    /** The server's own (accounts are shared by its account graphs). */
    @SessionScoped val auth: AuthRepository

    @OnGraphClose
    fun cancelAccountWork(@ActiveUserCoroutineScope scope: CoroutineScope) {
        scope.cancel()
    }

    @ContributesTo(SourceSessionScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        fun createAccountSessionGraph(@Provides account: AccountSession): AccountSessionGraph
    }
}
