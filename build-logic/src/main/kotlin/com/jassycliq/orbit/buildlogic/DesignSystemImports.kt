package com.jassycliq.orbit.buildlogic

/**
 * Finds imports of Material/foundation APIs that have an Orbit wrapper in `:core:designsystem`, so features
 * get the design system's behavior (throttleFirst on taps, loading states, ...) instead of the raw component.
 *
 * Add a component to [BANNED] when its wrapper lands. The wrappers themselves import the raw API with a
 * `// ds-wrapper` comment on the import line.
 */
object DesignSystemImports {
    const val MARKER = "ds-wrapper"

    /** Fully qualified raw API -> what to use instead. */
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

    private val import = Regex("""^\s*import\s+([\w.]+)(\s+as\s+\w+)?\s*(//.*)?$""")

    data class Finding(val line: Int, val raw: String, val replacement: String) {
        override fun toString() = "$line: $raw (use $replacement)"
    }

    fun scan(source: String, banned: Map<String, String> = BANNED): List<Finding> =
        source.lines().mapIndexedNotNull { index, line ->
            val name = import.find(line)?.groupValues?.get(1) ?: return@mapIndexedNotNull null
            val replacement = banned[name] ?: return@mapIndexedNotNull null
            if (MARKER in line) null else Finding(index + 1, name, replacement)
        }
}
