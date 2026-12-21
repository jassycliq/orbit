package com.jassycliq.orbit.data.media

import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class HostedMediaResolverTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private fun resolver(imgurKey: String = "my-id", handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        HostedMediaResolver(HttpClient(MockEngine(handler)), FakeSettings(imgurKey), json)

    private fun MockRequestHandleScope.ok(body: String, status: HttpStatusCode = HttpStatusCode.OK) = respond(body, status, jsonHeaders)

    // A thumbnail looks its video up before the viewer opens it; the viewer gets that answer, until it's old.
    @Test
    fun answersAreKeptForAWhileAndFailuresAreNot() = runTest {
        var requests = 0
        var up = false
        val time = TestTimeSource()
        val resolver = resolver {
            requests++
            if (up) ok("""{"data":{"id":"a","images":[{"id":"one","type":"image/jpeg","width":1,"height":1,"link":"https://i.imgur.com/one.jpg"}]}}""") else ok("{}", HttpStatusCode.TooManyRequests)
        }.also { it.clock = time }
        val album = HostedMedia(MediaHost.ImgurAlbum, "a")
        assertFailsWith<MediaResolveException> { resolver.resolve(album) }
        up = true
        val files = resolver.resolve(album)
        assertEquals(files, resolver.resolve(album))
        assertEquals(2, requests)
        time += 11.minutes
        resolver.resolve(album)
        assertEquals(3, requests)
    }

    @Test
    fun imgurAlbumsLoadImagesAndAnimatedEntries() = runTest {
        val requests = mutableListOf<String>()
        var auth: String? = null
        val items = resolver { request ->
            requests += request.url.toString()
            auth = request.headers[HttpHeaders.Authorization]
            ok(
                """{"data":{"id":"AbC12dE","title":"My trip","images":[
                  {"id":"one","type":"image/jpeg","animated":false,"width":1200,"height":800,"link":"https://i.imgur.com/one.jpg","description":"Day one"},
                  {"id":"two","type":"image/gif","animated":true,"width":480,"height":270,"link":"https://i.imgur.com/two.gif",
                   "mp4":"https://i.imgur.com/two.mp4","has_sound":false,"title":null,"description":null}
                ]},"success":true,"status":200}""",
            )
        }.resolve(HostedMedia(MediaHost.ImgurAlbum, "AbC12dE"))
        assertEquals(listOf("https://api.imgur.com/3/album/AbC12dE"), requests)
        assertEquals("Client-ID my-id", auth)
        assertEquals(ResolvedMedia("https://i.imgur.com/one.jpg", false, false, 1200, 800, "Day one", null), items[0])
        val gif = items[1]
        assertTrue(gif.isVideo)
        assertFalse(gif.hasSound)
        assertEquals("https://i.imgur.com/two.mp4", gif.url)
        assertEquals("https://i.imgur.com/twoh.jpg", gif.posterUrl)
    }

    @Test
    fun imgurGalleryLinkToASingleImageFallsBackToTheImage() = runTest {
        val items = resolver { request ->
            if ("/album/" in request.url.toString()) {
                ok("""{"data":{"error":"Unable to find an album with the id"},"status":404}""", HttpStatusCode.NotFound)
            } else {
                ok("""{"data":{"id":"solo","type":"image/png","width":10,"height":20,"link":"https://i.imgur.com/solo.png","title":"Solo"}}""")
            }
        }.resolve(HostedMedia(MediaHost.ImgurAlbum, "solo"))
        assertEquals(listOf(ResolvedMedia("https://i.imgur.com/solo.png", false, false, 10, 20, "Solo", null)), items)
    }

    @Test
    fun imgurNeedsAKeyAndExplainsRefusals() = runTest {
        val missing = assertFailsWith<MediaResolveException> {
            resolver(imgurKey = " ") { error("should not be called") }.resolve(HostedMedia(MediaHost.ImgurAlbum, "AbC12dE"))
        }
        assertEquals(MediaFailure(MediaError.MissingImgurKey, MediaHost.ImgurAlbum), missing.failure)
        val refused = assertFailsWith<MediaResolveException> {
            resolver { ok("""{"data":{"error":"Bad client"},"status":403}""", HttpStatusCode.Forbidden) }.resolve(HostedMedia(MediaHost.ImgurAlbum, "AbC12dE"))
        }
        assertEquals(MediaFailure(MediaError.KeyRejected, MediaHost.ImgurAlbum, 403), refused.failure)
    }

    @Test
    fun redGifsUsesATemporaryTokenAndRenewsItOnce() = runTest {
        var tokens = 0
        var gifCalls = 0
        val agents = mutableSetOf<String?>()
        val resolver = resolver { request ->
            agents += request.headers[HttpHeaders.UserAgent]
            when {
                request.url.encodedPath.endsWith("/auth/temporary") -> ok("""{"token":"t${++tokens}"}""")
                request.headers[HttpHeaders.Authorization] == "Bearer t1" -> {
                    gifCalls++
                    ok("""{"error":"expired"}""", HttpStatusCode.Unauthorized)
                }
                else -> {
                    gifCalls++
                    ok(
                        """{"gif":{"id":"happyfluffycat","width":1080,"height":1920,"hasAudio":true,
                          "urls":{"sd":"https://media.redgifs.com/Cat-mobile.mp4","hd":"https://media.redgifs.com/Cat.mp4","poster":"https://media.redgifs.com/Cat-poster.jpg"}}}""",
                    )
                }
            }
        }
        val gif = resolver.resolve(HostedMedia(MediaHost.RedGifs, "happyfluffycat")).single()
        assertEquals(ResolvedMedia("https://media.redgifs.com/Cat.mp4", true, true, 1080, 1920, null, "https://media.redgifs.com/Cat-poster.jpg"), gif)
        assertEquals(2, tokens)
        assertEquals(2, gifCalls)
        assertEquals(setOf<String?>("Orbit"), agents)
        // The renewed token is reused.
        resolver.resolve(HostedMedia(MediaHost.RedGifs, "happyfluffycat"))
        assertEquals(2, tokens)
    }

    @Test
    fun streamableReadsTheMp4AndExplainsProcessing() = runTest {
        val video = resolver {
            ok(
                """{"status":2,"title":"Goal","thumbnail_url":"//cdn.streamable.com/image/abc12.jpg",
                  "files":{"mp4":{"url":"https://cdn.streamable.com/video/mp4/abc12.mp4?token=x","width":1280,"height":720}}}""",
            )
        }.resolve(HostedMedia(MediaHost.Streamable, "abc12")).single()
        assertEquals("https://cdn.streamable.com/video/mp4/abc12.mp4?token=x", video.url)
        assertEquals("https://cdn.streamable.com/image/abc12.jpg", video.posterUrl)
        assertEquals("Goal", video.caption)

        val processing = assertFailsWith<MediaResolveException> {
            resolver { ok("""{"status":1,"files":{}}""") }.resolve(HostedMedia(MediaHost.Streamable, "abc12"))
        }
        assertEquals(MediaError.StillProcessing, processing.failure.error)
    }

    private class FakeSettings(imgur: String) : SettingsRepository {
        override val credentials: Flow<ApiCredentials> = flowOf(ApiCredentials(imgurClientId = imgur))
        override val appearance: Flow<AppearanceSettings> = flowOf(AppearanceSettings())
        override val comments: Flow<CommentSettings> = flowOf(CommentSettings())
        override val feed: Flow<FeedSettings> = flowOf(FeedSettings())
        override suspend fun updateCredentials(credentials: ApiCredentials) = Unit
        override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) = Unit
        override suspend fun updateComments(transform: (CommentSettings) -> CommentSettings) = Unit
        override suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings) = Unit
    }
}
