package com.jassycliq.orbit.data.media

import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.SaveKind
import com.jassycliq.orbit.core.model.SaveRequest
import com.jassycliq.orbit.core.model.directSaveRequests

/**
 * The files Save / Download stores for a post's [media]: Reddit's own files directly, and an Imgur album's
 * images or a RedGIFs / Streamable video after a lookup on the host (which throws like [MediaResolver.resolve]).
 */
suspend fun MediaResolver.saveRequests(media: Media): List<SaveRequest> = when (media) {
    is Media.Hosted -> resolve(HostedMedia(media.host, media.id)).map { it.toSaveRequest() }
    else -> media.directSaveRequests().orEmpty()
}

/** A looked-up file as a save: images, silent loops (GIFs) and videos with sound. */
fun ResolvedMedia.toSaveRequest(): SaveRequest = SaveRequest(
    url = url,
    kind = when {
        !isVideo -> SaveKind.Image
        !hasSound -> SaveKind.Gif
        else -> SaveKind.Video
    },
)
