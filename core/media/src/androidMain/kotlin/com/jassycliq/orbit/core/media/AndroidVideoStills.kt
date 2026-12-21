package com.jassycliq.orbit.core.media

import coil3.ComponentRegistry
import coil3.map.Mapper
import com.jassycliq.orbit.core.coil.media3.VideoStill
import com.jassycliq.orbit.core.coil.media3.videoStills
import com.jassycliq.orbit.core.designsystem.components.VideoFrame
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

/**
 * With the shared surface on, a posterless video's [VideoFrame] loads as a Media3 [VideoStill] through the players'
 * cache; off, it's left to the designsystem's own fetcher.
 */
@ContributesBinding(AppScope::class)
internal class AndroidVideoStills(private val streams: VideoStreams, private val sharedSurface: SharedSurface) : VideoStillComponents {
    override fun addTo(components: ComponentRegistry.Builder) {
        components
            .add(Mapper<VideoFrame, VideoStill> { data, _ -> if (sharedSurface.enabled.value) VideoStill(data.url) else null })
            .videoStills(streams::newMediaSources)
    }
}
