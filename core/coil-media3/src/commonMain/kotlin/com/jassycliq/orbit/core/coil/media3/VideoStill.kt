package com.jassycliq.orbit.core.coil.media3

import coil3.key.Keyer
import coil3.request.Options

/**
 * Coil model for one frame of the video at [uri]: the frame nearest [positionMs] that can be decoded on its own.
 * Loads where the platform's video stills are registered with the ImageLoader (`videoStills` on Android) and is an
 * ordinary failed request anywhere else.
 */
data class VideoStill(val uri: String, val positionMs: Long = 0L)

/** Memory cache key of a [VideoStill]. The still itself isn't written to disk; the video bytes it came from are. */
internal object VideoStillKeyer : Keyer<VideoStill> {
    override fun key(data: VideoStill, options: Options): String = "video-still:${data.positionMs}:${data.uri}" // not-ui-text: cache key
}
