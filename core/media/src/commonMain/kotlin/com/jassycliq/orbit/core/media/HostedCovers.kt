package com.jassycliq.orbit.core.media

import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageResult
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.MediaStill
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.delay

/**
 * Lets the app's image loader show a [MediaStill.HostedCover]: it asks the host for the cover's address and loads
 * that like any other picture, so it shares the caches with the viewer's poster (the same address). A page not
 * asked about before waits [AUTOPLAY_SETTLE_MS] first, so a fling past dozens of rows asks the host nothing.
 */
@Inject
@SingleIn(AppScope::class)
class HostedCovers(private val lookup: HostedVideoLookup) : Interceptor {
    /** Pages looked up lately, the oldest first. The lookup remembers the answers, so these show at once. */
    private val known = LinkedHashSet<HostedMedia>()

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val page = (request.data as? MediaStill.HostedCover)?.page ?: return chain.proceed()
        if (page !in known) delay(AUTOPLAY_SETTLE_MS)
        val cover = lookup.coverOf(page)
            ?: return ErrorResult(image = null, request = request, throwable = IllegalStateException("No cover for $page"))
        known += page
        if (known.size > MAX_KNOWN) known.remove(known.first())
        return chain.withRequest(request.newBuilder().data(cover).build()).proceed()
    }

    private companion object {
        const val MAX_KNOWN = 100
    }
}
