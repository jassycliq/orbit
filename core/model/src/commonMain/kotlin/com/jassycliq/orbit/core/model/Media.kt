package com.jassycliq.orbit.core.model

/** What a post renders inline and opens in the media viewer. */
sealed interface Media {
    data object None : Media

    data class Image(val url: String, val width: Int, val height: Int, val previewUrl: String? = null) : Media

    /** A Reddit gallery or multi-image post: swiped horizontally in the viewer. */
    data class Gallery(val images: List<Image>, val captions: List<String?> = emptyList()) : Media

    /** Video (or a GIF served as mp4). [isGif] media loops silently. */
    data class Video(
        val url: String,
        val hlsUrl: String?,
        val width: Int,
        val height: Int,
        val posterUrl: String?,
        val isGif: Boolean,
    ) : Media

    /** External link with an optional preview image. */
    data class Link(val url: String, val previewUrl: String?) : Media
}
