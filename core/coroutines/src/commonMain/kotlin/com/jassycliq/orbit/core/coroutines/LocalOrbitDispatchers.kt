package com.jassycliq.orbit.core.coroutines

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * The graph's [OrbitDispatchers] for composables that aren't built by DI (image pickers, media savers).
 * `OrbitApp` provides the injected instance; the default only serves previews and screenshot tests.
 */
val LocalOrbitDispatchers = staticCompositionLocalOf {
    OrbitDispatchers(main = Dispatchers.Main, io = Dispatchers.IO, default = Dispatchers.Default)
}
