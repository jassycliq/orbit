package com.jassycliq.orbit.checks.designsystem

/**
 * Raw Material/foundation APIs that have an Orbit wrapper in `:core:designsystem`, and what to use instead.
 * Add a component here when its wrapper lands; the wrapper's own import of the raw API takes `// ds-wrapper`.
 */
object DesignSystemWrappers {
    /** Fully qualified raw API (or `package.*`) -> what to use instead. */
    val BANNED: Map<String, String> = buildMap {
        // Buttons: throttleFirst on click plus a `loading` state (OrbitButtons.kt).
        put("androidx.compose.material3.Button", "OrbitButton")
        put("androidx.compose.material3.ElevatedButton", "OrbitButton")
        put("androidx.compose.material3.FilledTonalButton", "OrbitFilledTonalButton")
        put("androidx.compose.material3.OutlinedButton", "OrbitOutlinedButton")
        put("androidx.compose.material3.TextButton", "OrbitTextButton")
        put("androidx.compose.material3.IconButton", "OrbitIconButton")
        put("androidx.compose.material3.FilledIconButton", "OrbitFilledTonalIconButton")
        put("androidx.compose.material3.FilledTonalIconButton", "OrbitFilledTonalIconButton")
        put("androidx.compose.material3.OutlinedIconButton", "OrbitIconButton")
        put("androidx.compose.material3.FloatingActionButton", "OrbitExtendedFab")
        put("androidx.compose.material3.SmallFloatingActionButton", "OrbitExtendedFab")
        put("androidx.compose.material3.LargeFloatingActionButton", "OrbitExtendedFab")
        put("androidx.compose.material3.ExtendedFloatingActionButton", "OrbitExtendedFab")
        // Taps on rows and other surfaces: throttleFirst (Throttle.kt).
        put("androidx.compose.foundation.clickable", "throttledClickable")
        put("androidx.compose.foundation.combinedClickable", "throttledCombinedClickable")
    }
}
