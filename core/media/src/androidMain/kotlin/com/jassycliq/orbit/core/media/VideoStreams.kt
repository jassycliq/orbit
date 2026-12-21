package com.jassycliq.orbit.core.media

import android.app.Application
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import com.jassycliq.orbit.core.model.MediaLinks
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/** How everything here reads a video, players, preloads and stills alike: the one video cache, then the network. */
@OptIn(UnstableApi::class)
@SingleIn(AppScope::class)
@Inject
class VideoStreams(private val context: Application, videoCache: VideoCache) {
    // RedGIFs signs its file links for the user agent that looked them up, so every read sends the same one.
    internal val network: DataSource.Factory by lazy {
        DefaultDataSource.Factory(context, DefaultHttpDataSource.Factory().setUserAgent(MediaLinks.MEDIA_USER_AGENT))
    }

    // The app's one video cache, sized by the media cache setting (VideoCache); opens with the first video.
    internal val cache: Cache by lazy { videoCache.cache }

    // A broken cache (disk full, file gone) must not break playback: those reads fall back to the network.
    private val cached: DataSource.Factory by lazy {
        CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(network)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    /** A factory of its own for each thread that builds sources (Media3's isn't thread safe); they share the cache. */
    internal fun newMediaSources(): MediaSource.Factory = DefaultMediaSourceFactory(context).setDataSourceFactory(cached)
}
