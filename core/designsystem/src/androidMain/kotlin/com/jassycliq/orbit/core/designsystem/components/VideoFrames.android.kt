package com.jassycliq.orbit.core.designsystem.components

import android.media.MediaMetadataRetriever
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options
import coil3.size.pxOrElse
import com.jassycliq.orbit.core.model.MediaLinks

internal actual fun videoFrameFetcher(): Fetcher.Factory<VideoFrame>? = VideoFrameFetcher.Factory()

/**
 * Reads the first frame of a remote video with [MediaMetadataRetriever], which streams only the bytes it needs
 * (range requests), scaled down to the request's size. Coil runs fetchers off the main thread.
 */
private class VideoFrameFetcher(private val data: VideoFrame, private val options: Options) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val retriever = MediaMetadataRetriever()
        try {
            // RedGIFs signs links per user agent, so every media request sends Orbit's.
            retriever.setDataSource(data.url, mapOf(USER_AGENT to MediaLinks.MEDIA_USER_AGENT))
            val width = options.size.width.pxOrElse { 0 }
            val height = options.size.height.pxOrElse { 0 }
            val frame = if (width > 0 && height > 0) {
                retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, width, height)
            } else {
                retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
            checkNotNull(frame) { "No frame in ${data.url}" } // not-ui-text: error message
            return ImageFetchResult(image = frame.asImage(), isSampled = width > 0 && height > 0, dataSource = DataSource.NETWORK)
        } finally {
            retriever.release()
        }
    }

    class Factory : Fetcher.Factory<VideoFrame> {
        override fun create(data: VideoFrame, options: Options, imageLoader: ImageLoader): Fetcher = VideoFrameFetcher(data, options)
    }
}

private const val USER_AGENT = "User-Agent" // not-ui-text: HTTP header
