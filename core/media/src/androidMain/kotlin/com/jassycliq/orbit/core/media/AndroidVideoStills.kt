package com.jassycliq.orbit.core.media

import coil3.ComponentRegistry
import coil3.map.Mapper
import com.jassycliq.orbit.core.coil.media3.VideoStill
import com.jassycliq.orbit.core.coil.media3.videoStills
import com.jassycliq.orbit.core.model.MediaStill
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

/** A posterless video's [MediaStill.VideoFrame] loads as a Media3 [VideoStill], through the players' cache. */
@ContributesBinding(AppScope::class)
internal class AndroidVideoStills(private val streams: VideoStreams) : VideoStillComponents {
    override fun addTo(components: ComponentRegistry.Builder) {
        components
            .add(Mapper<MediaStill.VideoFrame, VideoStill> { data, _ -> VideoStill(data.url) })
            .videoStills(streams::newMediaSources)
    }
}
