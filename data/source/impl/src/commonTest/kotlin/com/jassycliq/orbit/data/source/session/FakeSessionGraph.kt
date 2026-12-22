package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.core.coroutines.childScope
import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import com.jassycliq.orbit.data.settings.CommentSortMemoryRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.SearchHistoryRepository
import com.jassycliq.orbit.data.settings.testing.InMemoryReadHistoryRepository
import com.jassycliq.orbit.data.settings.testing.InMemorySavedCategoryRepository
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.ContentCache
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.SubmitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow

/** A session graph over [auth], making a [FakeAccountGraph] for whichever account is active. */
internal class FakeSessionGraph(
    override val session: SourceSession,
    parent: CoroutineScope,
    override val auth: AuthRepository = FakeAccounts(),
    private val onAccountGraph: (FakeAccountGraph) -> Unit = {},
) : SourceSessionGraph {
    var closed = false
    override val coroutineScope = parent.childScope()
    override val accounts by lazy {
        AccountSessions(session, auth, { account -> FakeAccountGraph(account, auth, coroutineScope).also(onAccountGraph) }, coroutineScope)
    }

    override fun close() {
        closed = true
        coroutineScope.cancel()
    }
}

/** An account graph with only the parts the tests use. */
internal class FakeAccountGraph(
    override val account: AccountSession,
    override val auth: AuthRepository,
    parent: CoroutineScope,
) : AccountSessionGraph {
    var closed = false
    override val coroutineScope = parent.childScope()
    override fun close() {
        closed = true
        coroutineScope.cancel()
    }

    override val readHistory = InMemoryReadHistoryRepository()
    override val savedCategories = InMemorySavedCategoryRepository()
    override val postVisits = object : PostVisitRepository {
        override suspend fun recordVisit(postId: String, nowSeconds: Long): Long? = null
    }
    override val communityPrefs: CommunityPrefsRepository get() = error("unused")
    override val commentSorts: CommentSortMemoryRepository get() = error("unused")
    override val searchHistory: SearchHistoryRepository get() = error("unused")
    override val cache: ContentCache get() = error("unused")
    override val content: ContentRepository get() = error("unused")
    override val inbox: InboxRepository get() = error("unused")
    override val submit: SubmitRepository get() = error("unused")
}

/** A server's accounts, kept in [accounts] by the test so they outlive a session. Signing in takes [PASSWORD]. */
internal class FakeAccounts(override val accounts: MutableStateFlow<Accounts> = MutableStateFlow(Accounts())) : AuthRepository {
    override val authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override suspend fun switchAccount(username: String) { accounts.value = accounts.value.switchTo(username) }
    override suspend fun removeAccount(username: String) { accounts.value = accounts.value.remove(username) }
    override suspend fun moveAccount(from: Int, to: Int) = Unit
    override suspend fun signOut() = Unit
    override suspend fun beginAuthorization() = AuthorizationRequest(url = "https://example.com", redirectUri = "orbit://", state = "state")

    /** The "code" is the username; anything without one fails. */
    override suspend fun completeAuthorization(request: AuthorizationRequest, redirectUrl: String): Result<AuthState.SignedIn> =
        signInWithPassword(redirectUrl.substringAfter("code=", ""), if ("code=" in redirectUrl) PASSWORD else "")

    override suspend fun signInWithPassword(username: String, password: String, twoFactorCode: String?): Result<AuthState.SignedIn> {
        if (password != PASSWORD) return Result.failure(IllegalArgumentException("Wrong password"))
        accounts.value = accounts.value.add(username)
        return Result.success(AuthState.SignedIn(username))
    }

    companion object {
        const val PASSWORD = "right"
    }
}
