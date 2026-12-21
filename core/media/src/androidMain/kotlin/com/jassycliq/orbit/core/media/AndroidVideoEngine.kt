package com.jassycliq.orbit.core.media

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.preload.PreCacheHelper
import com.jassycliq.orbit.core.model.MediaLinks
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import java.io.File
import java.io.IOException

/**
 * Media3 players that read through one on-disk video cache, and Media3's [PreCacheHelper] filling that cache
 * ahead of them: progressive files get their first bytes, HLS playlists their first segments. Built lazily, on
 * the first video the app shows. Preloads go through a [PreloadQueue] so only a couple download at once.
 */
@OptIn(UnstableApi::class)
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AndroidVideoEngine(private val context: Application) : VideoEngine {
    // RedGIFs signs its file links for the user agent that looked them up, so players and preloads send the same one.
    private val network: DataSource.Factory by lazy {
        DefaultDataSource.Factory(context, DefaultHttpDataSource.Factory().setUserAgent(MediaLinks.MEDIA_USER_AGENT))
    }

    // One cache per directory per process (SimpleCache locks its folder), so it lives here, app-scoped. Least
    // recently used videos go first once it's full; Android may also clear it with the rest of cacheDir.
    private val cache: Cache by lazy {
        SimpleCache(File(context.cacheDir, CACHE_DIR), LeastRecentlyUsedCacheEvictor(CACHE_BYTES), StandaloneDatabaseProvider(context))
    }

    // A broken cache (disk full, file gone) must not break playback: those reads fall back to the network.
    private val cached: DataSource.Factory by lazy {
        CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(network)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    private val queue = PreloadQueue()
    private val running = HashMap<String, Running>()
    private val main by lazy { Handler(Looper.getMainLooper()) }

    private class Running(val helper: PreCacheHelper, val finished: () -> Unit, val timeout: Runnable)

    // Callbacks arrive on the main looper, where the queue lives. Errors count as done: the player will try again
    // (and report the error) if the video is ever played.
    // An HLS stream (v.redd.it) lists several qualities; without limits a preload would fetch the start of every
    // one. It takes one instead: the best up to 720p, which is what a player usually opens with on Wi-Fi. Should
    // the player pick another, the playlists and audio are still cached, so it saves those round trips.
    private val preCache: PreCacheHelper.Factory by lazy {
        val oneQuality = TrackSelectionParameters.Builder(context)
            .setMaxVideoSize(PRELOAD_MAX_SIDE, PRELOAD_MAX_SIDE)
            .setForceHighestSupportedBitrate(true)
            .build()
        PreCacheHelper.Factory(context, cache, network, Looper.getMainLooper()).setTrackSelectionParameters(oneQuality).setListener(
            object : PreCacheHelper.Listener {
                override fun onPreCacheCompleted(mediaItem: MediaItem) = done(mediaItem)
                override fun onPrepareError(mediaItem: MediaItem, error: IOException) = done(mediaItem)
                override fun onDownloadError(mediaItem: MediaItem, error: IOException) = done(mediaItem)
            },
        )
    }

    override fun createPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer =
        ExoVideoPlayer(context, DefaultMediaSourceFactory(context).setDataSourceFactory(cached), source, loop, muted, startPositionMs)

    override fun preload(source: VideoSource, startPositionMs: Long): VideoPreload =
        queue.enqueue(source.key) { finished ->
            val item = source.toMediaItem()
            val helper = preCache.create(item)
            // A host that refuses the file makes the helper retry for a long while without a word; give its turn
            // to the next video instead.
            val timeout = Runnable { done(item) }
            running[source.key] = Running(helper, finished, timeout)
            main.postDelayed(timeout, PRELOAD_TIMEOUT_MS)
            helper.preCache(startPositionMs, PRELOAD_DURATION_MS)
            val stop = {
                running.remove(source.key)?.let {
                    main.removeCallbacks(it.timeout)
                    it.helper.release(false)
                }
                Unit
            }
            stop
        }

    // Releasing keeps what's already cached and frees the helper's loader thread. It's posted rather than done
    // inside the helper's own callback.
    private fun done(mediaItem: MediaItem) {
        val ended = running.remove(mediaItem.mediaId) ?: return
        main.removeCallbacks(ended.timeout)
        main.post { ended.helper.release(false) }
        ended.finished()
    }

    private companion object {
        const val CACHE_DIR = "video"
        const val CACHE_BYTES = 256L * 1024 * 1024
        const val PRELOAD_MAX_SIDE = 1280
        const val PRELOAD_TIMEOUT_MS = 15_000L
    }
}
