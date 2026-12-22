package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.testing.InMemoryContentRepository
import com.jassycliq.orbit.core.model.FeedSortChoice
import app.cash.turbine.ReceiveTurbine
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.core.navigation.LocalDetailsBeside
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.retained.LocalRetainedStateRegistry
import com.slack.circuit.retained.RetainedStateRegistry
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import dev.zacsweers.metro.createGraphFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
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
    @Test
    fun comingBackToTheFeedKeepsWhatItLoaded() = runTest {
        val graph = graph()
        val source = graph.content
        val registry = RetainedStateRegistry()
        graph.presenter().test(LocalRetainedStateRegistry provides registry, LocalDensity provides Density(1f)) {
            assertEquals(listOf("a", "b"), awaitLoaded().posts.map { it.id })
            // Leaving: the nav stack saves the screen's retained values before it leaves composition.
            registry.saveAll()
            cancelAndIgnoreRemainingEvents()
        }
        // Coming back: a new presenter for the same screen, over the same retained values.
        graph.presenter().test(LocalRetainedStateRegistry provides registry, LocalDensity provides Density(1f)) {
            val back = awaitItem()
            // The very first state already has the posts: no loading pass, and no new request.
            assertEquals(listOf("a", "b"), back.posts.map { it.id })
            assertFalse(back.isLoading)
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, source.feedRequests.size)
    }

    @Test
    fun comingBackToTheFeedKeepsItsLayoutFromTheFirstFrame() = runTest {
        // Closing the media viewer brings the feed back while the media flies home to its row. If the first
        // frame fell back to the default Large layout until settings loaded again, the rows sat elsewhere and
        // the flight headed for another post before the compact rows snapped in.
        val graph = graph()
        graph.settings.appearance.value = AppearanceSettings(postLayout = PostLayout.Compact)
        val registry = RetainedStateRegistry()
        graph.presenter().test(LocalRetainedStateRegistry provides registry, LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.layout != PostLayout.Compact) state = awaitItem()
            registry.saveAll()
            cancelAndIgnoreRemainingEvents()
        }
        graph.presenter().test(LocalRetainedStateRegistry provides registry, LocalDensity provides Density(1f)) {
            assertEquals(PostLayout.Compact, awaitItem().layout)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun thePostInThePaneStaysOpenUntilItIsHidden() = runTest {
        val graph = graph()
        graph.presenter().test(LocalDensity provides Density(1f), LocalDetailsBeside provides true) {
            val state = awaitLoaded()
            state.eventSink(FeedEvent.OpenPost(state.posts.last()))
            var shown = expectMostRecentItem()
            assertEquals("b", shown.selectedPost?.postId)
            shown.eventSink(FeedEvent.Hide(shown.posts.first()))
            testScheduler.advanceUntilIdle()
            shown = expectMostRecentItem()
            assertEquals("b", shown.selectedPost?.postId)
            shown.eventSink(FeedEvent.Hide(shown.posts.last()))
            testScheduler.advanceUntilIdle()
            assertEquals(null, expectMostRecentItem().selectedPost)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** Whatever opened it (the row, a link's thumbnail, a key): the window decides where a post goes, not the tap. */
    @Test
    fun aPostOpensInThePaneOnlyWhereThereIsOne() = runTest {
        listOf(true, false).forEach { twoPane ->
            val screen = FeedScreen(null)
            val navigator = FakeNavigator(screen)
            graph().presenter(screen, navigator).test(LocalDensity provides Density(1f), LocalDetailsBeside provides twoPane) {
                val state = awaitLoaded()
                state.eventSink(FeedEvent.OpenPost(state.posts.last()))
                if (twoPane) {
                    assertEquals("b", expectMostRecentItem().selectedPost?.postId)
                    navigator.expectNoGoToEvents()
                } else {
                    assertEquals<Screen>(PostScreen("b", "pics"), navigator.awaitNextScreen())
                }
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun theTabRootShowsTheDefaultFeedAndFollowsIt() = runTest {
        val graph = graph()
        graph.communityPrefs.defaultFeed.value = DefaultFeed("popular")
        graph.presenter(FeedScreen(isDefaultFeed = true)).test(LocalDensity provides Density(1f)) {
            val state = awaitLoaded()
            assertFalse(state.canGoBack)
            assertTrue(state.isAggregate)
            // Only the default feed loaded: nothing was requested before the setting was read.
            assertEquals(listOf<String?>("popular"), graph.content.feedRequests.map { it.community })
            graph.communityPrefs.defaultFeed.value = DefaultFeed("kotlin")
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals("kotlin", graph.content.feedRequests.last().community)
    }

    @Test
    fun withoutRetainedStateItLoadsAgain() = runTest {
        // The control for the test above: with nothing retained (the old behavior) coming back loads page 1 again.
        val graph = graph()
        val source = graph.content
        repeat(2) {
            graph.presenter().test(LocalDensity provides Density(1f)) {
                awaitLoaded()
                cancelAndIgnoreRemainingEvents()
            }
        }
        assertEquals(2, source.feedRequests.size)
    }

    @Test
    fun refreshStillLoadsAgain() = runTest {
        val graph = graph()
        val source = graph.content
        graph.presenter().test(LocalDensity provides Density(1f)) {
            awaitLoaded().eventSink(FeedEvent.Refresh)
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(2, source.feedRequests.size)
    }

    /** The first state that has finished loading page 1. */
    private suspend fun ReceiveTurbine<FeedState>.awaitLoaded(): FeedState {
        var state = awaitItem()
        while (state.isLoading) state = awaitItem()
        return state
    }

    @Test
    fun opensOnTheDefaultPostsSort() = runTest {
        val graph = graph()
        val source = graph.content
        graph.settings.feed.value = FeedSettings(defaultSort = FeedSortChoice(FeedSort.Top, TimeRange.Week))
        graph.presenter().test(LocalDensity provides Density(1f)) {
            val loaded = awaitLoaded()
            assertEquals(FeedSort.Top, loaded.sort)
            assertEquals(TimeRange.Week, loaded.timeRange)
            cancelAndIgnoreRemainingEvents()
        }
        // One load, with the setting: never a first pass on a placeholder sort.
        assertEquals(listOf(FeedSortChoice(FeedSort.Top, TimeRange.Week)), source.feedRequests.map { FeedSortChoice(it.sort, it.time) })
    }

    @Test
    fun rememberSubredditSortReopensOnThePickedSort() = runTest {
        val graph = graph()
        graph.settings.feed.value = FeedSettings(rememberSubredditSort = true)
        val pics = FeedScreen("pics")
        graph.presenter(pics).test(LocalDensity provides Density(1f)) {
            awaitLoaded().eventSink(FeedEvent.ChangeSort(FeedSort.New, null))
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(mapOf("pics" to FeedSortChoice(FeedSort.New)), graph.communityPrefs.sorts.value)
        graph.presenter(pics).test(LocalDensity provides Density(1f)) {
            assertEquals(FeedSort.New, awaitLoaded().sort)
            cancelAndIgnoreRemainingEvents()
        }
        // With the setting off the default wins again.
        graph.settings.feed.value = FeedSettings(rememberSubredditSort = false)
        graph.presenter(pics).test(LocalDensity provides Density(1f)) {
            assertEquals(FeedSort.Best, awaitLoaded().sort)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun autoHideReadCanBeTurnedOffInSubreddits() = runTest {
        val graph = graph()
        graph.readHistory.readPostIds.value = listOf("a")
        graph.settings.feed.value = FeedSettings(autoHideRead = true, autoHideReadOffInSubreddits = true)
        graph.presenter(FeedScreen("pics")).test(LocalDensity provides Density(1f)) {
            assertEquals(listOf("a", "b"), awaitLoaded().posts.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
        // Home still hides read posts.
        graph.presenter().test(LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.posts.size != 1) state = awaitItem()
            assertEquals(listOf("b"), state.posts.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun inFeedSearchShowsResultsThenTheFeedAgain() = runTest {
        val graph = graph()
        val source = graph.content
        graph.presenter(FeedScreen("pics")).test(LocalDensity provides Density(1f)) {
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
        assertEquals(listOf(InMemoryContentRepository.SearchRequest("cats", "pics", SearchSort.Relevance, time = null, after = null)), source.searches)
    }

    @Test
    fun searchScreenOpensOnItsQuery() = runTest {
        val graph = graph()
        val source = graph.content
        graph.presenter(FeedScreen(query = "kotlin")).test(LocalDensity provides Density(1f)) {
            val loaded = awaitLoaded()
            assertEquals(listOf("s"), loaded.posts.map { it.id })
            assertEquals(false, loaded.search?.canClose)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(0, source.feedRequests.size)
        assertEquals(listOf(InMemoryContentRepository.SearchRequest("kotlin", null, SearchSort.Relevance, time = null, after = null)), source.searches)
    }

    @Test
    fun deletingYourPostTakesItOffTheFeed() = runTest {
        val graph = graph()
        val source = graph.content
        graph.presenter().test(LocalDensity provides Density(1f)) {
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
        val graph = graph()
        val source = graph.content
        graph.presenter().test(LocalDensity provides Density(1f)) {
            val loaded = awaitLoaded()
            loaded.eventSink(FeedEvent.SetNsfw(loaded.posts.first(), nsfw = true))
            var state = awaitItem()
            while (!state.posts.first().isNsfw) state = awaitItem()
            testScheduler.advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(ContentRef.Post("a") to true), source.nsfwMarks)
    }

    @Test
    fun predictionsPostsNeverShow() = runTest {
        val graph = graph()
        graph.content.posts += post("p").copy(url = "https://www.reddit.com/r/pics/predictions?tournament=1")
        graph.presenter().test(LocalDensity provides Density(1f)) {
            assertEquals(listOf("a", "b"), awaitLoaded().posts.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun aFeedOpensOnWhatItShowedLastTimeAndThenRefreshes() = runTest {
        val graph = graph()
        val answer = CompletableDeferred<Unit>()
        graph.cache.put(CacheKey.Feed(null, FeedSortChoice.Default.sort, FeedSortChoice.Default.timeRange), Page(listOf(post("old")), after = "next"))
        graph.content.gate = answer
        graph.presenter().test(LocalDensity provides Density(1f)) {
            assertEquals(listOf("old"), awaitLoaded().posts.map { it.id })
            answer.complete(Unit)
            var state = awaitItem()
            while (state.posts.map { it.id } != listOf("a", "b")) state = awaitItem()
            assertFalse(state.isLoading)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, graph.content.feedRequests.size)
    }

    @Test
    fun homeWithNoSubscriptionsShowsAllAndSaysSo() = runTest {
        // Lemmy and PieFed: a signed-in Home lists only subscriptions, so a new account's Home comes back empty.
        val graph = graph()
        val source = graph.content
        source.feedPage = { feed, _ -> if (feed == "all") Page(listOf(post("x")), after = null) else Page(emptyList(), after = null) }
        graph.auth.accounts.value = Accounts(listOf("jose"), active = "jose")
        graph.presenter().test(LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.posts.isEmpty()) state = awaitItem()
            assertEquals(listOf("x"), state.posts.map { it.id })
            assertTrue(state.homeShowsAll)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(null, "all"), source.feedRequests.map { it.community })
    }

    @Test
    fun anEmptyHomeWithSubscriptionsSaysThereAreNoPosts() = runTest {
        val graph = graph()
        val source = graph.content
        source.feedPage = { _, _ -> Page(emptyList(), after = null) }
        source.subscriptions = listOf(Subreddit("pics", title = "pics", subscribers = 0, iconUrl = null, isNsfw = false, publicDescription = ""))
        graph.auth.accounts.value = Accounts(listOf("jose"), active = "jose")
        graph.presenter().test(LocalDensity provides Density(1f)) {
            val state = awaitLoaded()
            assertEquals(FeedEmptyReason.NoPosts, state.emptyReason)
            assertFalse(state.homeShowsAll)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf<String?>(null), source.feedRequests.map { it.community })
    }

    @Test
    fun aPageThatIsAllFilteredLoadsTheNextOne() = runTest {
        // Page 1 is only read posts, which Auto Hide Read drops; the list must not stop on "Nothing left to read".
        val graph = graph()
        graph.content.feedPage = { _, after ->
            if (after == null) Page(listOf(post("a"), post("b")), after = "2") else Page(listOf(post("c")), after = null)
        }
        graph.readHistory.readPostIds.value = listOf("a", "b")
        graph.settings.feed.value = FeedSettings(autoHideRead = true)
        graph.presenter().test(LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.posts.isEmpty()) state = awaitItem()
            assertEquals(listOf("c"), state.posts.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun aFeedThatIsAllFilteredSaysSo() = runTest {
        val graph = graph()
        graph.readHistory.readPostIds.value = listOf("a", "b")
        graph.settings.feed.value = FeedSettings(autoHideRead = true)
        graph.presenter().test(LocalDensity provides Density(1f)) {
            var state = awaitLoaded()
            while (state.emptyReason != FeedEmptyReason.Filtered) state = awaitItem()
            assertTrue(state.posts.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** Every feed starts with posts a and b, and every search finds s. */
    private fun TestScope.graph(): FeedTestGraph =
        createGraphFactory<FeedTestGraph.Factory>().create(OrbitDispatchers.single(UnconfinedTestDispatcher(testScheduler))).apply {
            content.posts = listOf(post("a"), post("b"))
            content.searchResults = listOf(post("s"))
        }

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
}
