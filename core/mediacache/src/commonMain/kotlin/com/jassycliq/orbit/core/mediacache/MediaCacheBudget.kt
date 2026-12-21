package com.jassycliq.orbit.core.mediacache

import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.model.MediaCacheLimits
import com.jassycliq.orbit.core.model.MediaCacheSize
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The live media cache budget every store sizes itself from. Starts at the default (1 GB) and follows the setting,
 * so a store built before the settings file is read still gets a sane limit, then resizes.
 */
@SingleIn(AppScope::class)
@Inject
class MediaCacheBudget(source: MediaCacheSizeSource, @AppCoroutineScope scope: CoroutineScope) {
    val limits: StateFlow<MediaCacheLimits> = source.size
        .map { it.limits }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, MediaCacheSize.Default.limits)
}
