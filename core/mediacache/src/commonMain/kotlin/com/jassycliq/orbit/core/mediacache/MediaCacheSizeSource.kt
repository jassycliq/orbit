package com.jassycliq.orbit.core.mediacache

import com.jassycliq.orbit.core.model.MediaCacheSize
import kotlinx.coroutines.flow.Flow

/** Where the user's media cache size comes from (Settings › Media); bound by the settings store. */
interface MediaCacheSizeSource {
    val size: Flow<MediaCacheSize>
}
