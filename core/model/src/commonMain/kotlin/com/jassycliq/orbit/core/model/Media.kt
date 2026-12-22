package com.jassycliq.orbit.core.model

import kotlinx.serialization.Serializable

/** What a post renders inline and opens in the media viewer. */
@Serializable
sealed interface Media {
    @Serializable
    data object None : Media

    /**
     * A still or [animated] image. Animated ones (GIF files no host transcoded to mp4, as Lemmy and PieFed
     * serve them) play inline under the same autoplay rules as videos, and loop in the viewer.
     */
    @Serializable
    data class Image(
        val url: String,
        val width: Int,
        val height: Int,
        val previewUrl: String? = null,
        val animated: Boolean = false,
    ) : Media

    /** A Reddit gallery or multi-image post: swiped horizontally in the viewer. */
    @Serializable
    data class Gallery(val images: List<Image>, val captions: List<String?> = emptyList()) : Media

    /** Video (or a GIF served as mp4). [isGif] media loops silently. */
    @Serializable
    data class Video(
        val url: String,
        val hlsUrl: String?,
        val width: Int,
        val height: Int,
        val posterUrl: String?,
        val isGif: Boolean,
    ) : Media

    /**
     * Media on a host that needs a lookup (an Imgur album, a RedGIFs or Streamable video Reddit didn't
     * transcode): it loads from the host when it opens in the viewer. Reddit only gives the cover's preview,
     * so the feed shows that with an album or play badge.
     */
    @Serializable
    data class Hosted(
        val url: String,
        val host: MediaHost,
        val id: String,
        val previewUrl: String?,
        val width: Int,
        val height: Int,
    ) : Media

    /** External link with an optional preview image. */
    @Serializable
    data class Link(val url: String, val previewUrl: String?) : Media
}
