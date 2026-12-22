package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.media.HostedVideoLookup
import com.jassycliq.orbit.core.media.VideoSource
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.data.media.MediaResolver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding

/**
 * Looks hosted videos up ahead of the viewer with the viewer's own [MediaResolver], which remembers the answer,
 * so the viewer opens on the same link (and the same preloaded bytes) without asking again. A failure is
 * silent here: the viewer asks again and shows why.
 */
@ContributesBinding(AppScope::class)
internal class ResolverVideoLookup(private val resolver: MediaResolver) : HostedVideoLookup {
    override suspend fun videoOf(media: HostedMedia): VideoSource? =
        runSuspendCatching { resolver.resolve(media) }.getOrNull()?.singleOrNull()?.takeIf { it.isVideo }
            ?.let { VideoSource(url = it.url, isGif = !it.hasSound) }

    override suspend fun coverOf(media: HostedMedia): String? =
        runSuspendCatching { resolver.resolve(media) }.getOrNull()?.firstOrNull()?.let { it.posterUrl ?: it.url.takeUnless { _ -> it.isVideo } }
}
