package com.jassycliq.orbit.feature.post

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.navigation.LinkedMediaKey
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.feature.media.screen.LinkedFrom
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.retained.LocalRetainedStateRegistry
import com.slack.circuit.retained.RetainedStateRegistry
import com.slack.circuit.test.CircuitReceiveTurbine
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import dev.zacsweers.metro.createGraphFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** Opening a post shows what was loaded before from its first frame, and brings it up to date without moving it. */
class PostPresenterTest {
    private val answer = CompletableDeferred<PostWithComments>()
    private val top = CacheKey.Thread("p", CommentSort.Top)

    @Test
    fun aPostOpenedBeforeShowsItsCommentsOnTheFirstFrame() = opening({ cache.put(top, thread("a", "b")) }) {
        val first = awaitItem()
        assertEquals("p", first.post?.id)
        assertEquals(listOf("a", "b"), first.ids)
        assertFalse(first.isLoading)

        // The refresh brings one more comment, which waits for a tap.
        answer.complete(thread("b", "new", "a"))
        val refreshed = awaitUntil { it.waitingCount == 1 }
        assertEquals(listOf("a", "b"), refreshed.ids)
        refreshed.eventSink(PostEvent.ShowWaitingComments)
        val shown = awaitUntil { it.arrivedIndex != null }
        assertEquals(listOf("b", "new", "a"), shown.ids)
        assertEquals(1, shown.arrivedIndex)
        assertTrue(shown.rows[1].isNew)
    }

    @Test
    fun aPostFromAListShowsWhileItsCommentsLoad() = opening({ cache.posts["p"] = post() }) {
        val first = awaitItem()
        assertEquals("p", first.post?.id)
        assertTrue(first.isLoading)
        answer.complete(thread("a"))
        val loaded = awaitUntil { !it.isLoading }
        assertEquals(listOf("a"), loaded.ids)
        assertEquals(0, loaded.waitingCount)
    }

    @Test
    fun aThreadFromAnEarlierRunShowsBeforeTheSourceAnswers() = opening({ cache.putOnDisk(top, thread("a")) }) {
        assertEquals(listOf("a"), awaitUntil { !it.isLoading }.ids)
        assertFalse(answer.isCompleted)
    }

    @Test
    fun aFailedRefreshKeepsTheCommentsAndSaysSo() = opening({ cache.put(top, thread("a")) }) {
        answer.completeExceptionally(IllegalStateException("offline"))
        val failed = awaitUntil { it.message != null }
        assertEquals(listOf("a"), failed.ids)
        assertNull(failed.error)
    }

    @Test
    fun aFirstOpenThatFailsShowsTheErrorUnderThePost() = opening({ cache.posts["p"] = post() }) {
        answer.completeExceptionally(IllegalStateException("offline"))
        val failed = awaitUntil { it.error != null }
        assertEquals("p", failed.post?.id)
        assertFalse(failed.isLoading)
    }

    /** Pull to refresh asks for the thread as it is now, so nothing is held back. */
    @Test
    fun pullingToRefreshShowsTheNewThread() = opening({
        cache.put(top, thread("a"))
        answer.complete(thread("a", "new"))
    }) {
        awaitUntil { it.waitingCount == 1 }.eventSink(PostEvent.Refresh)
        assertEquals(listOf("a", "new"), awaitUntil { it.ids.size == 2 }.ids)
    }

    /** A comment's image opens from its own place; the same one blurred just opens. */
    @Test
    fun mediaInACommentOpensFromItsPlace() = runTest {
        val screen = PostScreen("p", "pics")
        val navigator = FakeNavigator(screen)
        val graph = graph().apply { cache.put(top, thread("a")) }
        val image = Media.Image("https://lemmy.world/a.webp", 0, 0)
        graph.presenter(screen, navigator).test(LocalRetainedStateRegistry provides RetainedStateRegistry(), LocalDensity provides Density(1f)) {
            val state = awaitItem()
            state.eventSink(PostEvent.OpenLinkedMedia(image, LinkedMediaKey("a", 1)))
            val viewer = assertIs<MediaViewerScreen>(navigator.awaitNextScreen())
            assertEquals(LinkedFrom("a", 1), viewer.linkedFrom)
            assertEquals(image.url, viewer.items.single().url)
            assertFalse(viewer.fromPostMedia)
            state.eventSink(PostEvent.OpenLinkedMedia(image, from = null, fromSelfText = true))
            val linked = assertIs<MediaViewerScreen>(navigator.awaitNextScreen())
            assertNull(linked.linkedFrom)
            assertTrue(linked.fromPostLink)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private val PostState.ids get() = rows.map { it.node.id }

    private suspend fun CircuitReceiveTurbine<PostState>.awaitUntil(matches: (PostState) -> Boolean): PostState {
        while (true) awaitItem().let { if (matches(it)) return it }
    }

    private fun opening(prepare: PostTestGraph.() -> Unit, check: suspend CircuitReceiveTurbine<PostState>.() -> Unit) = runTest {
        val graph = graph().apply(prepare)
        graph.presenter(PostScreen("p", "pics")).test(LocalRetainedStateRegistry provides RetainedStateRegistry(), LocalDensity provides Density(1f)) {
            check()
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun TestScope.graph(): PostTestGraph =
        createGraphFactory<PostTestGraph.Factory>().create(OrbitDispatchers.single(UnconfinedTestDispatcher(testScheduler))).apply {
            content.thread = { _, _ -> answer.await() }
        }

    /** Comments by id; "new" is the only one posted later. */
    private fun thread(vararg ids: String) = PostWithComments(
        post(),
        ids.map { CommentNode.Comment(it, 0, "a", it, 1, if (it == "new") 2 else 1, false, false, VoteDirection.None, false, null, emptyList()) },
    )

    private fun post() = Post(
        id = "p", title = "Post", author = "someone", subreddit = "pics", score = 1, commentCount = 2, createdUtcSeconds = 0, permalink = "", url = "",
        domain = "", selfText = "", isSelf = true, isNsfw = false, isSpoiler = false, isStickied = false, flair = null,
        vote = VoteDirection.None, isSaved = false, thumbnailUrl = null, media = Media.None,
    )
}
