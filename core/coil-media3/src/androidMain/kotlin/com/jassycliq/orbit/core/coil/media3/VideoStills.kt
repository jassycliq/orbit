package com.jassycliq.orbit.core.coil.media3

import android.graphics.Bitmap
import androidx.annotation.OptIn
import androidx.core.graphics.scale
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.inspector.frame.FrameExtractor
import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.decode.DecodeUtils
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options
import coil3.size.pxOrElse
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ExecutionException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

/**
 * Lets the ImageLoader load [VideoStill]s with Media3. [mediaSources] is asked for once, on the first still: give it
 * the factory the app's players use and a still reads the bytes they cached (and leaves its own for them), with
 * their headers and any format they can open. Media3 extracts one still at a time.
 */
@OptIn(UnstableApi::class)
fun ComponentRegistry.Builder.videoStills(mediaSources: () -> MediaSource.Factory): ComponentRegistry.Builder =
    add(VideoStillKeyer).add(VideoStillFetcher.Factory(mediaSources))

@OptIn(UnstableApi::class)
internal class VideoStillFetcher(
    private val data: VideoStill,
    private val options: Options,
    private val mediaSources: MediaSource.Factory,
) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val extractor = FrameExtractor.Builder(options.context, MediaItem.fromUri(data.uri))
            .setMediaSourceFactory(mediaSources)
            // A frame that decodes alone: the exact one could need seconds of video before it.
            .setSeekParameters(SeekParameters.CLOSEST_SYNC)
            .build()
        val frame = extractor.use { it.getFrame(data.positionMs).await().bitmap }
        val still = frame.scaledDownFor(options)
        return ImageFetchResult(image = still.asImage(), isSampled = still !== frame, dataSource = DataSource.NETWORK)
    }

    // One MediaSource.Factory for every still: Media3 rebuilds its extracting player whenever it changes.
    class Factory(mediaSources: () -> MediaSource.Factory) : Fetcher.Factory<VideoStill> {
        private val mediaSources by lazy(mediaSources)

        override fun create(data: VideoStill, options: Options, imageLoader: ImageLoader): Fetcher =
            VideoStillFetcher(data, options, mediaSources)
    }
}

/** This frame at the size the request will draw it, keeping its shape; itself when it's already that small. */
internal fun Bitmap.scaledDownFor(options: Options): Bitmap {
    val factor = DecodeUtils.computeSizeMultiplier(
        srcWidth = width,
        srcHeight = height,
        dstWidth = options.size.width.pxOrElse { width },
        dstHeight = options.size.height.pxOrElse { height },
        scale = options.scale,
    )
    if (factor >= 1.0) return this
    return scale((width * factor).roundToInt().coerceAtLeast(1), (height * factor).roundToInt().coerceAtLeast(1))
}

/** Cancelling a still that hasn't started takes it out of Media3's queue; one under way finishes unseen. */
private suspend fun <T> ListenableFuture<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addListener(
        {
            if (isCancelled) {
                continuation.cancel()
            } else {
                try {
                    continuation.resume(get())
                } catch (e: ExecutionException) {
                    continuation.resumeWithException(e.cause ?: e)
                }
            }
        },
        Runnable::run,
    )
    continuation.invokeOnCancellation { cancel(false) }
}
