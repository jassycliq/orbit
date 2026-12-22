package com.jassycliq.orbit.feature.media

import dev.zacsweers.metro.createGraphFactory
import com.jassycliq.orbit.feature.media.screen.toViewerScreen
import com.jassycliq.orbit.feature.media.screen.toLinkedViewerScreen
import com.jassycliq.orbit.core.navigation.PostMediaKey
import com.jassycliq.orbit.core.navigation.LinkedMediaKey
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.data.media.MediaError
import com.jassycliq.orbit.data.media.MediaFailure
import com.jassycliq.orbit.data.media.MediaResolveException
import com.jassycliq.orbit.data.media.MediaResolver
import com.jassycliq.orbit.data.media.ResolvedMedia
import com.jassycliq.orbit.feature.media.screen.HostedSource
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.UnmuteVideos
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.feature.media.screen.mediaViewerScreenFor
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class MediaViewerPresenterTest {
    private val redGifs = MediaViewerScreen(emptyList(), hosted = HostedSource(MediaHost.RedGifs, "cat", "https://redgifs.com/watch/cat"))

    @Test
    fun hostedMediaLoadsIntoThePager() = runTest {
        val resolver = FakeResolver { listOf(ResolvedMedia("https://media.redgifs.com/Cat.mp4", true, false, 720, 1280, posterUrl = "https://p.jpg")) }
        graph(resolver).presenter(redGifs).test {
            assertTrue(awaitItem().hostedLoading)
            var loaded = awaitItem()
            while (loaded.items.isEmpty()) loaded = awaitItem()
            assertEquals(
                listOf(MediaItem("https://media.redgifs.com/Cat.mp4", isVideo = true, width = 720, height = 1280, posterUrl = "https://p.jpg", isGif = true)),
                loaded.items,
            )
            assertEquals(false, loaded.hostedLoading)
            assertEquals(listOf(HostedMedia(MediaHost.RedGifs, "cat")), resolver.requests)
        }
    }

    @Test
    fun failuresShowAndRetryLooksAgain() = runTest {
        var fail = true
        val resolver = FakeResolver {
            if (fail) throw MediaResolveException(MediaFailure(MediaError.Removed, MediaHost.RedGifs, 404))
            listOf(ResolvedMedia("https://media.redgifs.com/Cat.mp4", true, true, 0, 0))
        }
        graph(resolver).presenter(redGifs).test {
            var failed = awaitItem()
            while (failed.hostedFailure == null) failed = awaitItem()
            assertEquals(MediaFailure(MediaError.Removed, MediaHost.RedGifs, 404), failed.hostedFailure)
            fail = false
            failed.eventSink(MediaViewerEvent.RetryHosted)
            var state = awaitItem()
            while (state.items.isEmpty()) state = awaitItem()
            assertEquals(false, state.items.single().isGif)
            assertEquals(2, resolver.requests.size)
        }
    }

    @Test
    fun mediaSettingsDecideHowTheViewerPlays() = runTest {
        val graph = graph()
        graph.settings.appearance.value = AppearanceSettings(showControlsWhenOpened = false, unmuteVideos = UnmuteVideos.Remember, viewerMuted = true, loopVideosWithAudio = false)
        val screen = MediaViewerScreen(listOf(MediaItem("https://v.redd.it/a/DASH_720.mp4", isVideo = true, width = 0, height = 0)))
        graph.presenter(screen).test {
            var state = awaitItem()
            while (state.playback == null) state = awaitItem()
            assertEquals(ViewerPlayback(showControls = false, startMuted = true, loopWithAudio = false), state.playback)
            // Unmuting in the viewer is remembered for the next video.
            state.eventSink(MediaViewerEvent.MuteChosen(muted = false))
            while (state.playback?.startMuted != false) state = awaitItem()
            assertEquals(false, graph.settings.appearance.value.viewerMuted)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun alwaysAndNeverIgnoreTheRememberedChoice() {
        assertEquals(false, AppearanceSettings(unmuteVideos = UnmuteVideos.Always, viewerMuted = true).toViewerPlayback().startMuted)
        assertEquals(true, AppearanceSettings(unmuteVideos = UnmuteVideos.Never, viewerMuted = false).toViewerPlayback().startMuted)
    }

    @Test
    fun albumsFromASelfTextLinkKeepThePostToolbar() = runTest {
        val graph = graph(dispatcher = UnconfinedTestDispatcher(testScheduler))
        graph.content.posts = listOf(linkedPost("p1"))
        val screen = mediaViewerScreenFor("https://i.imgur.com/cat.png", linkedPostId = "p1")!!
        val navigator = FakeNavigator(screen)
        graph.presenter(screen, navigator).test {
            var state = awaitItem()
            while (state.linkedPost == null) state = awaitItem()
            state.eventSink(MediaViewerEvent.VoteLinkedPost(VoteDirection.Up))
            while (state.linkedPost?.vote != VoteDirection.Up) state = awaitItem()
            assertEquals(11, state.linkedPost?.score)
            // Comments goes back to the post the link was in, rather than opening it again.
            state.eventSink(MediaViewerEvent.OpenComments)
            navigator.awaitPop()
            navigator.expectNoGoToEvents()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals<List<Pair<ContentRef, VoteDirection>>>(listOf(ContentRef.Post("p1") to VoteDirection.Up), graph.content.votes)
    }

    @Test
    fun commentsClosesTheViewerForThePost() = runTest {
        val screen = MediaViewerScreen(listOf(MediaItem("https://i.redd.it/a.png", isVideo = false, width = 0, height = 0)), postId = "p1", fromPostMedia = true)
        val navigator = FakeNavigator(screen)
        graph().presenter(screen, navigator).test {
            val state = awaitItem()
            assertEquals(true, state.hasComments)
            state.eventSink(MediaViewerEvent.OpenComments)
            navigator.awaitPop()
            assertEquals<Screen>(PostScreen("p1"), navigator.awaitNextScreen())
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** What the media flies from: its place in a comment, the post's thumbnail, or nothing for a plain link. */
    @Test
    fun mediaFliesFromWhereItWasOpened() = runTest {
        val image = Media.Image("https://i.redd.it/a.png", 0, 0)
        val keys = listOf(
            image.toLinkedViewerScreen(LinkedMediaKey("c1", 2)),
            image.toViewerScreen(postId = "p1"),
            mediaViewerScreenFor(image.url),
        ).map { screen ->
            var key: Any? = null
            graph().presenter(screen!!, FakeNavigator(screen)).test {
                key = awaitItem().sharedKey
                cancelAndIgnoreRemainingEvents()
            }
            key
        }
        assertEquals(listOf(LinkedMediaKey("c1", 2), PostMediaKey("p1"), null), keys)
    }

    private fun TestScope.graph(
        resolver: MediaResolver = FakeResolver { emptyList() },
        dispatcher: TestDispatcher = StandardTestDispatcher(testScheduler),
    ): MediaViewerTestGraph = createGraphFactory<MediaViewerTestGraph.Factory>().create(resolver, OrbitDispatchers.single(dispatcher))

    private fun linkedPost(id: String) = Post(
        id = id,
        title = "Trip photos",
        author = "someone",
        subreddit = "travel",
        score = 10,
        commentCount = 3,
        createdUtcSeconds = 0,
        permalink = "/r/travel/comments/$id/",
        url = "https://www.reddit.com/r/travel/comments/$id/",
        domain = "self.travel",
        selfText = "Album: https://imgur.com/a/cats",
        isSelf = true,
        isNsfw = false,
        isSpoiler = false,
        isStickied = false,
        flair = null,
        vote = VoteDirection.None,
        isSaved = false,
        thumbnailUrl = null,
        media = Media.None,
    )

    private class FakeResolver(private val answer: () -> List<ResolvedMedia>) : MediaResolver {
        val requests = mutableListOf<HostedMedia>()
        override suspend fun resolve(media: HostedMedia): List<ResolvedMedia> {
            requests += media
            return answer()
        }
    }
}
