package com.jassycliq.orbit.core.model

/** The image a feed or profile row shows for this media: a downsized preview when Reddit has one. */
fun Media.previewImageUrl(): String? = when (this) {
    is Media.Image -> previewUrl ?: url
    is Media.Gallery -> images.firstOrNull()?.let { it.previewUrl ?: it.url }
    is Media.Video -> posterUrl
    is Media.Link -> previewUrl
    is Media.Hosted -> previewUrl
    Media.None -> null
}

/**
 * The small image a compact feed or profile row shows, given the post's [thumbnailUrl]. Media that opens in the
 * viewer shows its own preview, so the shared element flies the same picture the viewer opens on: a source's
 * thumbnail can be a different picture (PieFed's gallery thumbnail is a collage of every image). Links, and
 * media with no preview of its own, fall back to the thumbnail.
 */
fun Media.rowThumbnailUrl(thumbnailUrl: String?): String? = when (this) {
    is Media.Link, Media.None -> thumbnailUrl ?: previewImageUrl()
    else -> previewImageUrl() ?: thumbnailUrl
}

/** Where to get a picture for media whose source sent none, so it still has a thumbnail to show and tap. */
sealed interface MediaStill {
    /** A frame from the video file at [url]. */
    data class VideoFrame(val url: String) : MediaStill

    /** The cover [page]'s host has for it, which takes a lookup there. */
    data class HostedCover(val page: HostedMedia) : MediaStill
}

/**
 * The stand-in for a missing poster (Lemmy and PieFed often send no thumbnail for videos): a frame from a video
 * file, or the host's own cover for a page (RedGIFs, Streamable, an Imgur album). Null when the media has a
 * picture of its own, or isn't something the viewer opens.
 */
fun Media.posterlessStill(): MediaStill? = when (this) {
    is Media.Video -> if (posterUrl == null) MediaStill.VideoFrame(url) else null
    is Media.Hosted -> if (previewUrl == null) MediaStill.HostedCover(HostedMedia(host, id)) else null
    is Media.Image, is Media.Gallery, is Media.Link, Media.None -> null
}

/** The largest still for the long-press peek: the full image, a video's poster, or a hosted cover. Links have none. */
fun Media.peekImageUrl(): String? = when (this) {
    is Media.Image -> url
    is Media.Gallery -> images.firstOrNull()?.url
    is Media.Video -> posterUrl
    is Media.Hosted -> previewUrl
    is Media.Link, Media.None -> null
}

/**
 * True for media that plays inline in a feed row or post header when autoplay allows it: videos, and
 * animated images (GIF files).
 */
fun Media.playsInline(): Boolean = this is Media.Video || (this is Media.Image && animated)

/** Width over height for laying out inline media, or 16:9 when the size is unknown. */
fun Media.aspectRatio(): Float {
    val (w, h) = when (this) {
        is Media.Image -> width to height
        is Media.Gallery -> images.firstOrNull()?.let { it.width to it.height } ?: (0 to 0)
        is Media.Video -> width to height
        is Media.Hosted -> width to height
        is Media.Link, Media.None -> 0 to 0
    }
    return if (w > 0 && h > 0) w.toFloat() / h else DEFAULT_ASPECT
}

private const val DEFAULT_ASPECT = 16f / 9f
