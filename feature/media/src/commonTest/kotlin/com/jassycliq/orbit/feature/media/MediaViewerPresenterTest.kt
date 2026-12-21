package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.PresenterScopes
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
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class MediaViewerPresenterTest {
    private val redGifs = MediaViewerScreen(emptyList(), hosted = HostedSource(MediaHost.RedGifs, "cat", "https://redgifs.com/watch/cat"))

    @Test
    fun hostedMediaLoadsIntoThePager() = runTest {
        val resolver = FakeResolver { listOf(ResolvedMedia("https://media.redgifs.com/Cat.mp4", true, false, 720, 1280, posterUrl = "https://p.jpg")) }
        MediaViewerPresenter(redGifs, FakeNavigator(redGifs), resolver, scopes()).test {
            assertTrue(awaitItem().hostedLoading)
            val loaded = awaitItem()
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
        MediaViewerPresenter(redGifs, FakeNavigator(redGifs), resolver, scopes()).test {
            awaitItem()
            val failed = awaitItem()
            assertEquals(MediaFailure(MediaError.Removed, MediaHost.RedGifs, 404), failed.hostedFailure)
            fail = false
            failed.eventSink(MediaViewerEvent.RetryHosted)
            var state = awaitItem()
            while (state.items.isEmpty()) state = awaitItem()
            assertEquals(false, state.items.single().isGif)
            assertEquals(2, resolver.requests.size)
        }
    }

    private fun TestScope.scopes() = PresenterScopes.forTest(OrbitDispatchers.single(StandardTestDispatcher(testScheduler)))

    private class FakeResolver(private val answer: () -> List<ResolvedMedia>) : MediaResolver {
        val requests = mutableListOf<HostedMedia>()
        override suspend fun resolve(media: HostedMedia): List<ResolvedMedia> {
            requests += media
            return answer()
        }
    }
}
