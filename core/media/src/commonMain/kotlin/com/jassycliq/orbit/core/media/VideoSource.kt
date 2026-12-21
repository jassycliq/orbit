package com.jassycliq.orbit.core.media

import com.jassycliq.orbit.core.model.Media

/**
 * What to play. [hlsUrl] wins when present: v.redd.it's progressive `fallback_url` has no audio track, its
 * HLS playlist does. GIFs (served as mp4) have no audio, so their UI hides the volume button.
 */
data class VideoSource(val url: String, val hlsUrl: String? = null, val isGif: Boolean = false) {
    /** Identity of the stream; the feed and the viewer share playback positions through it. */
    val key: String get() = hlsUrl ?: url
}

fun Media.Video.toVideoSource() = VideoSource(url = url, hlsUrl = hlsUrl, isGif = isGif)
