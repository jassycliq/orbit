package com.jassycliq.orbit.feature.app

import com.jassycliq.orbit.core.media.SharedSurfaceSetting
import com.jassycliq.orbit.data.settings.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Settings › Media › Shared video surface, for the video players. */
@ContributesBinding(AppScope::class)
internal class SettingsSharedSurface(settings: SettingsRepository) : SharedSurfaceSetting {
    override val enabled: Flow<Boolean> = settings.appearance.map { it.sharedVideoSurface }.distinctUntilChanged()
}
