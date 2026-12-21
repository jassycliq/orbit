package com.jassycliq.orbit.data.media

import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.MediaLinks
import com.jassycliq.orbit.data.settings.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class HostedMediaResolver(
    private val httpClient: HttpClient,
    private val settings: SettingsRepository,
    private val json: Json,
) : MediaResolver {
    /** Replaced in tests. */
    internal var clock: TimeSource = TimeSource.Monotonic

    private val redGifsAuth = Mutex()
    private var redGifsToken: String? = null

    private val lookupsLock = Mutex()
    private val lookups = LinkedHashMap<HostedMedia, Lookup>()

    /** One media's last answer; its lock makes a second asker (the viewer, right after its thumbnail) wait for the first. */
    private class Lookup {
        val lock = Mutex()
        var files: List<ResolvedMedia> = emptyList()
        var expires: TimeMark? = null
    }

    // Answers are kept for a while: thumbnails look their video up before the viewer opens it. Failures aren't.
    override suspend fun resolve(media: HostedMedia): List<ResolvedMedia> {
        val lookup = lookupsLock.withLock {
            // Taken out and put back, so the oldest entries come first.
            (lookups.remove(media) ?: Lookup()).also {
                lookups[media] = it
                while (lookups.size > MAX_LOOKUPS) lookups.remove(lookups.keys.first())
            }
        }
        return lookup.lock.withLock {
            if (lookup.expires?.hasPassedNow() == false) return@withLock lookup.files
            fetch(media).also {
                lookup.files = it
                lookup.expires = clock.markNow() + LOOKUP_LIFETIME
            }
        }
    }

    private suspend fun fetch(media: HostedMedia): List<ResolvedMedia> = try {
        when (media.host) {
            MediaHost.ImgurAlbum -> imgurAlbum(media.id)
            MediaHost.RedGifs -> listOf(redGifs(media.id))
            MediaHost.Streamable -> listOf(streamable(media.id))
        }
    } catch (e: IOException) {
        throw MediaResolveException(MediaFailure(MediaError.Unreachable, media.host))
    }

    private suspend fun imgurAlbum(albumId: String): List<ResolvedMedia> {
        val clientId = settings.credentials.first().imgurClientId.trim()
        if (clientId.isBlank()) throw MediaResolveException(MediaFailure(MediaError.MissingImgurKey, MediaHost.ImgurAlbum))
        val auth = "Client-ID $clientId"
        val album = httpClient.get("${ImgurJson.API}/album/$albumId") { header(HttpHeaders.Authorization, auth) }
        // Gallery links can point at a single image rather than an album.
        if (album.status == HttpStatusCode.NotFound) {
            val image = httpClient.get("${ImgurJson.API}/image/$albumId") { header(HttpHeaders.Authorization, auth) }
            val data = data(image)
            return listOf(ImgurJson.image(data) ?: throw failure(MediaHost.ImgurAlbum, image.status))
        }
        val data = data(album)
        if (album.status.value !in 200..299 || data == null) throw failure(MediaHost.ImgurAlbum, album.status)
        return ImgurJson.album(data).ifEmpty { throw MediaResolveException(MediaFailure(MediaError.Empty, MediaHost.ImgurAlbum)) }
    }

    private suspend fun redGifs(id: String): ResolvedMedia {
        var response = redGifsGif(id, redGifsToken())
        // Temporary tokens expire; fetch a fresh one once.
        if (response.status == HttpStatusCode.Unauthorized) {
            redGifsAuth.withLock { redGifsToken = null }
            response = redGifsGif(id, redGifsToken())
        }
        val body = parse(response)
        if (response.status.value !in 200..299 || body == null) throw failure(MediaHost.RedGifs, response.status)
        return RedGifsJson.gif(body) ?: throw failure(MediaHost.RedGifs, response.status)
    }

    private suspend fun redGifsToken(): String = redGifsAuth.withLock {
        redGifsToken ?: run {
            val response = httpClient.get("${RedGifsJson.API}/auth/temporary") { header(HttpHeaders.UserAgent, MediaLinks.MEDIA_USER_AGENT) }
            RedGifsJson.token(parse(response)) ?: throw failure(MediaHost.RedGifs, response.status)
        }.also { redGifsToken = it }
    }

    // RedGIFs signs its file links for this user agent, so the player sends the same one.
    private suspend fun redGifsGif(id: String, token: String): HttpResponse = httpClient.get("${RedGifsJson.API}/gifs/$id") {
        header(HttpHeaders.Authorization, "Bearer $token")
        header(HttpHeaders.UserAgent, MediaLinks.MEDIA_USER_AGENT)
    }

    private suspend fun streamable(code: String): ResolvedMedia {
        val response = httpClient.get("${StreamableJson.API}/videos/$code")
        val body = parse(response)
        if (response.status.value !in 200..299 || body == null) throw failure(MediaHost.Streamable, response.status)
        return StreamableJson.video(body) ?: throw MediaResolveException(
            MediaFailure(if (StreamableJson.isProcessing(body)) MediaError.StillProcessing else MediaError.Failed, MediaHost.Streamable, response.status.value),
        )
    }

    private suspend fun parse(response: HttpResponse): JsonObject? =
        runCatching { json.parseToJsonElement(response.bodyAsText()) }.getOrNull() as? JsonObject

    private suspend fun data(response: HttpResponse): JsonObject? = parse(response)?.get("data") as? JsonObject

    /** Maps a host's HTTP refusal to what the user is told. */
    private fun failure(host: MediaHost, status: HttpStatusCode) = MediaResolveException(
        MediaFailure(
            error = when (status) {
                HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden -> if (host == MediaHost.ImgurAlbum) MediaError.KeyRejected else MediaError.Failed
                HttpStatusCode.NotFound, HttpStatusCode.Gone -> MediaError.Removed
                HttpStatusCode.TooManyRequests -> MediaError.RateLimited
                else -> MediaError.Failed
            },
            host = host,
            status = status.value,
        ),
    )

    private companion object {
        const val MAX_LOOKUPS = 100

        /** Short, because RedGIFs signs its links and they stop working after a while. */
        val LOOKUP_LIFETIME = 10.minutes
    }
}
