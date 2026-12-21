package com.jassycliq.orbit.data.settings

import com.jassycliq.orbit.core.mediacache.MediaCacheSizeSource
import com.jassycliq.orbit.core.model.MediaCacheSize
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Settings › Media › Media cache size, for the media cache budget. */
@ContributesBinding(AppScope::class)
internal class SettingsMediaCacheSize(settings: SettingsRepository) : MediaCacheSizeSource {
    override val size: Flow<MediaCacheSize> = settings.appearance.map { it.mediaCacheSize }.distinctUntilChanged()
}
