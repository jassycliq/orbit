package com.jassycliq.orbit.data.applock

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Desktop has no system unlock prompt, so the lock can't be turned on there. */
@ContributesBinding(AppScope::class)
internal class DesktopSystemUnlock : SystemUnlock {
    override fun availability(): LockAvailability = LockAvailability.Unsupported

    override suspend fun authenticate(prompt: UnlockPrompt): UnlockResult = UnlockResult.Unavailable
}

/** The desktop window counts as always shown; there's no Recents preview to hide. */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class DesktopAppWindows : AppWindows {
    override val visible: StateFlow<Boolean> = MutableStateFlow(true)

    override fun hidePreviews(hide: Boolean) = Unit
}
