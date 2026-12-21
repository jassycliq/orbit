package com.jassycliq.orbit.core.designsystem.components

import coil3.ComponentRegistry
import coil3.fetch.Fetcher
import coil3.key.Keyer

/** A still taken from a video file, for media that came without a poster image. Load it through [RemoteImage]. */
data class VideoFrame(val url: String)

/**
 * Lets the ImageLoader load a [VideoFrame] where the platform can read one from a remote video. The frame comes
 * from a streamed read of the file's start, never a download of the whole video.
 */
fun ComponentRegistry.Builder.videoFrames(): ComponentRegistry.Builder = apply {
    val fetcher = videoFrameFetcher() ?: return@apply
    add(fetcher)
    add(Keyer<VideoFrame> { data, _ -> VIDEO_FRAME_KEY + data.url })
}

/** The platform's video-frame fetcher, or null where a posterless video keeps its blank tile. */
internal expect fun videoFrameFetcher(): Fetcher.Factory<VideoFrame>?

private const val VIDEO_FRAME_KEY = "orbit.frame:" // not-ui-text: cache key
