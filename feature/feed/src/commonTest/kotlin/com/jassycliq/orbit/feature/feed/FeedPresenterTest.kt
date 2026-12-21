package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.core.model.FeedSortChoice
import app.cash.turbine.ReceiveTurbine
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.AuthState
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.SourceSetup
import com.jassycliq.orbit.core.model.SourceStatus
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.media.MediaResolver
import com.jassycliq.orbit.data.media.ResolvedMedia
import com.jassycliq.orbit.data.auth.AuthorizationRequest
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.slack.circuit.retained.LocalRetainedStateRegistry
import com.slack.circuit.retained.RetainedStateRegistry
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

/**
 * The feed leaves composition whenever something covers it: the media viewer and the composer go on the app's
 * stack over the whole tab shell, and switching tabs swaps the tab's stack out. Coming back must show the same
 * posts without loading page 1 again (that reload is what reset the scroll position). The presenter reads
 * string resources, which need a density outside a real window.
 */
class FeedPresenterTest {
    private val screen = FeedScreen(null)

    @Test
    fun comingBackToTheFeedKeepsWhatItLoaded() = runTest {
        val source = FakeContent()
        val registry = RetainedStateRegistry()
        presenter(source).test(LocalRetainedStateRegistry provides registry, LocalDensity provides Density(1f)) {
            assertEquals(listOf("a", "b"), awaitLoaded().posts.map { it.id })
            // Leaving: the nav stack saves the screen's retained values before it leaves composition.
            registry.saveAll()
            cancelAndIgnoreRemainingEvents()
        }
        // Coming back: a new presenter for the same screen, over the same retained values.
        presenter(source).test(LocalRetainedStateRegistry provides registry, LocalDensity provides Density(1f)) {
            val back = awaitItem()
            // The very first state already has the posts: no loading pass, and no new request.
            assertEquals(listOf("a", "b"), back.posts.map { it.id })
            assertFalse(back.isLoading)
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, source.feedRequests)
    }

    @Test
    fun comingBackToTheFeedKeepsItsLayoutFromTheFirstFrame() = runTest {
        // Closing the media viewer brings the feed back while the media flies home to its row. If the first
        // frame fell back to the default Large layout until settings loaded again, the rows sat elsewhere and
        // the flight headed for another post before the compact rows snapped in.
        val source = FakeContent()
        val settings = FakeSettings().apply { appearance.value = AppearanceSettings(postLayout = PostLayout.Compact) }
        val registry = RetainedStateRegistry()
        presenter(source, settings = settings).test(LocalRetainedStateRegistry provides registry, LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.layout != PostLayout.Compact) state = awaitItem()
            registry.saveAll()
            cancelAndIgnoreRemainingEvents()
        }
        presenter(source, settings = settings).test(LocalRetainedStateRegistry provides registry, LocalDensity provides Density(1f)) {
            assertEquals(PostLayout.Compact, awaitItem().layout)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun withoutRetainedStateItLoadsAgain() = runTest {
        // The control for the test above: with nothing retained (the old behavior) coming back loads page 1 again.
        val source = FakeContent()
        repeat(2) {
            presenter(source).test(LocalDensity provides Density(1f)) {
                awaitLoaded()
                cancelAndIgnoreRemainingEvents()
            }
        }
        assertEquals(2, source.feedRequests)
    }

    @Test
    fun refreshStillLoadsAgain() = runTest {
        val source = FakeContent()
        presenter(source).test(LocalDensity provides Density(1f)) {
            awaitLoaded().eventSink(FeedEvent.Refresh)
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(2, source.feedRequests)
    }

    /** The first state that has finished loading page 1. */
    private suspend fun ReceiveTurbine<FeedState>.awaitLoaded(): FeedState {
        var state = awaitItem()
        while (state.isLoading) state = awaitItem()
        return state
    }

    @Test
    fun opensOnTheDefaultPostsSort() = runTest {
        val source = FakeContent()
        val settings = FakeSettings().apply { feed.value = FeedSettings(defaultSort = FeedSortChoice(FeedSort.Top, TimeRange.Week)) }
        presenter(source, settings = settings).test(LocalDensity provides Density(1f)) {
            val loaded = awaitLoaded()
            assertEquals(FeedSort.Top, loaded.sort)
            assertEquals(TimeRange.Week, loaded.timeRange)
            cancelAndIgnoreRemainingEvents()
        }
        // One load, with the setting: never a first pass on a placeholder sort.
        assertEquals(listOf(FeedSortChoice(FeedSort.Top, TimeRange.Week)), source.sorts)
    }

    @Test
    fun rememberSubredditSortReopensOnThePickedSort() = runTest {
        val source = FakeContent()
        val settings = FakeSettings().apply { feed.value = FeedSettings(rememberSubredditSort = true) }
        val prefs = FakeCommunityPrefs()
        val pics = FeedScreen("pics")
        presenter(source, pics, settings, prefs).test(LocalDensity provides Density(1f)) {
            awaitLoaded().eventSink(FeedEvent.ChangeSort(FeedSort.New, null))
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(mapOf("pics" to FeedSortChoice(FeedSort.New)), prefs.sorts.value)
        presenter(source, pics, settings, prefs).test(LocalDensity provides Density(1f)) {
            assertEquals(FeedSort.New, awaitLoaded().sort)
            cancelAndIgnoreRemainingEvents()
        }
        // With the setting off the default wins again.
        settings.feed.value = FeedSettings(rememberSubredditSort = false)
        presenter(source, pics, settings, prefs).test(LocalDensity provides Density(1f)) {
            assertEquals(FeedSort.Best, awaitLoaded().sort)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun autoHideReadCanBeTurnedOffInSubreddits() = runTest {
        val readHistory = FakeReadHistory().apply { readPostIds.value = listOf("a") }
        val on = FakeSettings().apply { feed.value = FeedSettings(autoHideRead = true, autoHideReadOffInSubreddits = true) }
        presenter(FakeContent(), FeedScreen("pics"), on, readHistory = readHistory).test(LocalDensity provides Density(1f)) {
            assertEquals(listOf("a", "b"), awaitLoaded().posts.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
        // Home still hides read posts.
        presenter(FakeContent(), FeedScreen(null), on, readHistory = readHistory).test(LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.posts.size != 1) state = awaitItem()
            assertEquals(listOf("b"), state.posts.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun inFeedSearchShowsResultsThenTheFeedAgain() = runTest {
        val source = FakeContent()
        presenter(source, FeedScreen("pics")).test(LocalDensity provides Density(1f)) {
            val feed = awaitLoaded()
            feed.eventSink(FeedEvent.OpenSearch)
            awaitItem().eventSink(FeedEvent.SearchTextChanged(" cats "))
            awaitItem().eventSink(FeedEvent.SubmitSearch)
            var state = awaitItem()
            while (state.isLoading || state.posts.map { it.id } != listOf("s")) state = awaitItem()
            assertEquals("cats", state.search?.query)
            state.eventSink(FeedEvent.CloseSearch)
            state = awaitItem()
            while (state.isLoading || state.search != null || state.posts.map { it.id } != listOf("a", "b")) state = awaitItem()
            assertEquals(null, state.search)
            cancelAndIgnoreRemainingEvents()
        }
        // Searched inside the feed's own community, with the source's first search sort.
        assertEquals(listOf<Triple<String, String?, SearchSort>>(Triple("cats", "pics", SearchSort.Relevance)), source.searches)
    }

    @Test
    fun searchScreenOpensOnItsQuery() = runTest {
        val source = FakeContent()
        presenter(source, FeedScreen(query = "kotlin")).test(LocalDensity provides Density(1f)) {
            val loaded = awaitLoaded()
            assertEquals(listOf("s"), loaded.posts.map { it.id })
            assertEquals(false, loaded.search?.canClose)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(0, source.feedRequests)
        assertEquals(listOf<Triple<String, String?, SearchSort>>(Triple("kotlin", null, SearchSort.Relevance)), source.searches)
    }

    @Test
    fun deletingYourPostTakesItOffTheFeed() = runTest {
        val source = FakeContent()
        presenter(source).test(LocalDensity provides Density(1f)) {
            val loaded = awaitLoaded()
            loaded.eventSink(FeedEvent.DeletePost(loaded.posts.first()))
            var state = awaitItem()
            while (state.posts.size != 1) state = awaitItem()
            assertEquals(listOf("b"), state.posts.map { it.id })
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf<ContentRef>(ContentRef.Post("a")), source.deleted)
    }

    @Test
    fun markingNsfwShowsAtOnceAndReachesTheSource() = runTest {
        val source = FakeContent()
        presenter(source).test(LocalDensity provides Density(1f)) {
            val loaded = awaitLoaded()
            loaded.eventSink(FeedEvent.SetNsfw(loaded.posts.first(), nsfw = true))
            var state = awaitItem()
            while (!state.posts.first().isNsfw) state = awaitItem()
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(ContentRef.Post("a") to true), source.nsfw)
    }

    @Test
    fun predictionsPostsNeverShow() = runTest {
        val source = FakeContent(extra = listOf(post("p").copy(url = "https://www.reddit.com/r/pics/predictions?tournament=1")))
        presenter(source).test(LocalDensity provides Density(1f)) {
            assertEquals(listOf("a", "b"), awaitLoaded().posts.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun homeWithNoSubscriptionsShowsAllAndSaysSo() = runTest {
        // Lemmy and PieFed: a signed-in Home lists only subscriptions, so a new account's Home comes back empty.
        val source = FakeContent(pages = { feed, _ -> if (feed == "all") Page(listOf(post("x")), after = null) else Page(emptyList(), after = null) })
        val auth = FakeAuth().apply { accounts.value = Accounts(listOf("jose"), active = "jose") }
        presenter(source, auth = auth).test(LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.posts.isEmpty()) state = awaitItem()
            assertEquals(listOf("x"), state.posts.map { it.id })
            assertTrue(state.homeShowsAll)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(null, "all"), source.feeds)
    }

    @Test
    fun anEmptyHomeWithSubscriptionsSaysThereAreNoPosts() = runTest {
        val source = FakeContent(pages = { _, _ -> Page(emptyList(), after = null) }, subscribed = listOf("pics"))
        val auth = FakeAuth().apply { accounts.value = Accounts(listOf("jose"), active = "jose") }
        presenter(source, auth = auth).test(LocalDensity provides Density(1f)) {
            val state = awaitLoaded()
            assertEquals(FeedEmptyReason.NoPosts, state.emptyReason)
            assertFalse(state.homeShowsAll)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf<String?>(null), source.feeds)
    }

    @Test
    fun aPageThatIsAllFilteredLoadsTheNextOne() = runTest {
        // Page 1 is only read posts, which Auto Hide Read drops; the list must not stop on "Nothing left to read".
        val source = FakeContent(pages = { _, after ->
            if (after == null) Page(listOf(post("a"), post("b")), after = "2") else Page(listOf(post("c")), after = null)
        })
        val readHistory = FakeReadHistory().apply { readPostIds.value = listOf("a", "b") }
        val settings = FakeSettings().apply { feed.value = FeedSettings(autoHideRead = true) }
        presenter(source, settings = settings, readHistory = readHistory).test(LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.posts.isEmpty()) state = awaitItem()
            assertEquals(listOf("c"), state.posts.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun aFeedThatIsAllFilteredSaysSo() = runTest {
        val readHistory = FakeReadHistory().apply { readPostIds.value = listOf("a", "b") }
        val settings = FakeSettings().apply { feed.value = FeedSettings(autoHideRead = true) }
        presenter(FakeContent(), settings = settings, readHistory = readHistory).test(LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.emptyReason != FeedEmptyReason.Filtered) state = awaitItem()
            assertTrue(state.posts.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun TestScope.presenter(
        source: ContentRepository,
        screen: FeedScreen = this@FeedPresenterTest.screen,
        settings: SettingsRepository = FakeSettings(),
        prefs: CommunityPrefsRepository = FakeCommunityPrefs(),
        readHistory: ReadHistoryRepository = FakeReadHistory(),
        auth: AuthRepository = FakeAuth(),
    ) = FeedPresenter(
        screen = screen,
        navigator = FakeNavigator(screen),
        source = source,
        settings = settings,
        auth = auth,
        readHistory = readHistory,
        savedCategories = FakeSavedCategories(),
        communityPrefs = prefs,
        mediaResolver = NoMediaLookups,
        mediaSaver = { },
        scopes = PresenterScopes.forTest(OrbitDispatchers.single(UnconfinedTestDispatcher(testScheduler))),
    )

    private fun post(id: String) = Post(
        id = id,
        title = "Post $id",
        author = "someone",
        subreddit = "pics",
        score = 1,
        commentCount = 0,
        createdUtcSeconds = 0,
        permalink = "/r/pics/comments/$id",
        url = "https://example.com/$id.png",
        domain = "example.com",
        selfText = "",
        isSelf = false,
        isNsfw = false,
        isSpoiler = false,
        isStickied = false,
        flair = null,
        vote = VoteDirection.None,
        isSaved = false,
        thumbnailUrl = null,
        media = Media.None,
    )

    private inner class FakeContent(
        private val extra: List<Post> = emptyList(),
        /** The page for a feed and cursor; by default every feed is posts a and b, then [extra]. */
        private val pages: ((feed: String?, after: String?) -> Page<Post>)? = null,
        private val subscribed: List<String> = emptyList(),
    ) : ContentRepository {
        var feedRequests = 0
        val sorts = mutableListOf<FeedSortChoice>()
        val feeds = mutableListOf<String?>()
        override val status = MutableStateFlow(SourceStatus(SourceKind.Reddit, SourceSetup.Ready))
        override val capabilities = MutableStateFlow(SourceCapabilities.All)
        override suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post> {
            feedRequests++
            sorts += FeedSortChoice(sort, time)
            if (after == null) feeds += community
            return pages?.invoke(community, after) ?: Page(listOf(post("a"), post("b")) + extra, after = null)
        }
        override suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String?, context: Int): PostWithComments = unused()
        override fun userWebUrl(username: String): String = unused()
        override suspend fun resolveShareLink(url: String): String = unused()
        override suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode> = unused()
        override suspend fun vote(target: ContentRef, direction: VoteDirection) = unused()
        override suspend fun setSaved(target: ContentRef, saved: Boolean) = unused()
        override suspend fun report(target: ContentRef, reason: String) = unused()
        override suspend fun setHidden(target: ContentRef.Post, hidden: Boolean) = unused()
        override suspend fun user(username: String): UserProfile = unused()
        override suspend fun userListing(username: String, section: ProfileSection, sort: ProfileSort, time: TimeRange?, after: String?): Page<ProfileItem> = unused()
        override suspend fun postsByIds(ids: List<String>): List<Post> = unused()
        override suspend fun setFollowing(username: String, following: Boolean) = unused()
        override suspend fun setFriend(username: String, friend: Boolean) = unused()
        override suspend fun setBlocked(username: String, blocked: Boolean) = unused()
        override suspend fun friends(): List<Friend> = unused()
        override suspend fun searchCommunities(query: String): List<Subreddit> = unused()
        val searches = mutableListOf<Triple<String, String?, SearchSort>>()
        override suspend fun searchPosts(query: String, community: String?, sort: SearchSort, time: TimeRange?, after: String?): Page<Post> {
            searches += Triple(query, community, sort)
            return Page(listOf(post("s")), after = null)
        }
        override suspend fun subscriptions(): List<Subreddit> = subscribed.map { Subreddit(it, title = it, subscribers = 0, iconUrl = null, isNsfw = false, publicDescription = "") }
        override suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment = unused()
        override suspend fun editText(target: ContentRef, markdown: String): String = unused()
        val deleted = mutableListOf<ContentRef>()
        val nsfw = mutableListOf<Pair<ContentRef.Post, Boolean>>()
        override suspend fun delete(target: ContentRef) {
            deleted += target
        }
        override suspend fun setNsfw(target: ContentRef.Post, nsfw: Boolean) {
            this.nsfw += target to nsfw
        }
        override suspend fun submitPost(submission: PostSubmission): String = unused()
    }

    private object NoMediaLookups : MediaResolver {
        override suspend fun resolve(media: HostedMedia): List<ResolvedMedia> = unused()
    }

    private class FakeSettings : SettingsRepository {
        override val credentials = MutableStateFlow(ApiCredentials())
        override val appearance = MutableStateFlow(AppearanceSettings())
        override val comments = MutableStateFlow(CommentSettings())
        override val feed = MutableStateFlow(FeedSettings())
        override suspend fun updateCredentials(credentials: ApiCredentials) { this.credentials.value = credentials }
        override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) { appearance.value = transform(appearance.value) }
        override suspend fun updateComments(transform: (CommentSettings) -> CommentSettings) { comments.value = transform(comments.value) }
        override suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings) { feed.value = transform(feed.value) }
    }

    private class FakeAuth : AuthRepository {
        override val authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
        override val accounts = MutableStateFlow(Accounts())
        override suspend fun beginAuthorization(): AuthorizationRequest = unused()
        override suspend fun completeAuthorization(redirectUrl: String): Result<AuthState.SignedIn> = unused()
        override suspend fun switchAccount(username: String) = unused()
        override suspend fun removeAccount(username: String) = unused()
        override suspend fun moveAccount(from: Int, to: Int) = unused()
        override suspend fun signOut() = unused()
    }

    private class FakeReadHistory : ReadHistoryRepository {
        override val readPostIds = MutableStateFlow(emptyList<String>())
        override suspend fun markRead(postId: String) = Unit
        override suspend fun clear() = Unit
    }

    private class FakeSavedCategories : SavedCategoryRepository {
        override val categories = MutableStateFlow(emptyList<String>())
        override val assignments = MutableStateFlow(emptyMap<String, String>())
        override suspend fun assign(key: String, category: String?) = Unit
        override suspend fun delete(category: String) = Unit
    }

    private class FakeCommunityPrefs : CommunityPrefsRepository {
        override val favorites = MutableStateFlow(emptyList<String>())
        override val defaultFeed = MutableStateFlow(DefaultFeed())
        override val sorts = MutableStateFlow(emptyMap<String, FeedSortChoice>())
        override suspend fun rememberSort(feedKey: String, choice: FeedSortChoice) {
            sorts.value = sorts.value + (feedKey to choice)
        }
        override suspend fun setFavorite(name: String, favorite: Boolean) = Unit
        override suspend fun moveFavorite(from: Int, to: Int) = Unit
        override suspend fun setDefaultFeed(feed: DefaultFeed) = Unit
    }
}

private fun unused(): Nothing = error("Not used by the feed tests")
