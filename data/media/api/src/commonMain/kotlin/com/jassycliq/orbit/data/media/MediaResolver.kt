package com.jassycliq.orbit.data.media

import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.MediaHost

/**
 * Looks up media that lives behind a host's page, for the viewer: Imgur albums (with the Imgur client id
 * the user entered in Settings › API keys), RedGIFs and Streamable videos.
 */
interface MediaResolver {
    /**
     * The files behind [media], in order: an album's entries, or the one video. Throws
     * [MediaResolveException] when the host refuses, the media is gone, or a needed key is missing.
     */
    suspend fun resolve(media: HostedMedia): List<ResolvedMedia>
}

/** One resolved file. Videos with [hasSound] false loop silently like GIFs. */
data class ResolvedMedia(
    val url: String,
    val isVideo: Boolean,
    val hasSound: Boolean,
    val width: Int,
    val height: Int,
    val caption: String? = null,
    val posterUrl: String? = null,
)

/** Why hosted media couldn't load. The UI words it for the user. */
enum class MediaError {
    /** Imgur albums need the user's Imgur client ID. */
    MissingImgurKey,
    KeyRejected,
    Removed,
    RateLimited,
    StillProcessing,
    Unreachable,
    Empty,
    Failed,
}

/** A failed lookup on [host]; [status] is the HTTP status when the host answered. */
data class MediaFailure(val error: MediaError, val host: MediaHost, val status: Int? = null)

class MediaResolveException(val failure: MediaFailure) : IllegalStateException("${failure.host} ${failure.error} ${failure.status ?: ""}".trim())
