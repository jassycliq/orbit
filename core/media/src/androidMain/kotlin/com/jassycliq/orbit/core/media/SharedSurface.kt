package com.jassycliq.orbit.core.media

import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** The live [SharedSurfaceSetting]. A player follows it from when it's built; one already playing stays as it is. */
@SingleIn(AppScope::class)
@Inject
class SharedSurface(setting: SharedSurfaceSetting, @AppCoroutineScope scope: CoroutineScope) {
    val enabled: StateFlow<Boolean> = setting.enabled.stateIn(scope, SharingStarted.Eagerly, false)
}
