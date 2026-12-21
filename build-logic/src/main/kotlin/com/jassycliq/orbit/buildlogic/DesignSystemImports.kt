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
        // Everything else a screen is built from (Orbit*.kt in :core:designsystem components). Kept raw on
        // purpose: MaterialTheme (colors, type, shapes), Text, Icon, Surface (a plain shaped container),
        // Snackbar state types, and the adaptive pane/navigation scaffolds.
        val m3 = "androidx.compose.material3"
        put("$m3.Scaffold", "OrbitScaffold")
        put("$m3.SnackbarHost", "OrbitScaffold(snackbar = ...) or OrbitSnackbarHost")
        put("$m3.TopAppBar", "OrbitTopBar")
        put("$m3.CenterAlignedTopAppBar", "OrbitTopBar")
        put("$m3.MediumTopAppBar", "OrbitTopBar")
        put("$m3.LargeTopAppBar", "OrbitTopBar(size = Large)")
        put("$m3.MediumFlexibleTopAppBar", "OrbitTopBar")
        put("$m3.LargeFlexibleTopAppBar", "OrbitTopBar(size = Large)")
        put("$m3.TopAppBarDefaults", "rememberOrbitTopBarScroll")
        put("$m3.TextField", "OrbitTextField")
        put("$m3.OutlinedTextField", "OrbitTextField")
        put("$m3.TextFieldDefaults", "OrbitTextField(style = ...)")
        put("$m3.OutlinedTextFieldDefaults", "OrbitTextField(style = ...)")
        put("$m3.Card", "OrbitCard")
        put("$m3.ElevatedCard", "OrbitCard")
        put("$m3.OutlinedCard", "OrbitCard")
        put("$m3.CardDefaults", "OrbitCard(tone = ...)")
        put("$m3.ListItem", "OrbitListItem")
        put("$m3.ListItemDefaults", "OrbitListItem(transparent = ...)")
        put("$m3.AssistChip", "OrbitTagChip")
        put("$m3.FilterChip", "OrbitFilterChip")
        put("$m3.InputChip", "OrbitInputChip")
        put("$m3.SuggestionChip", "OrbitSuggestionChip")
        put("$m3.AlertDialog", "OrbitAlertDialog")
        put("$m3.BasicAlertDialog", "OrbitAlertDialog")
        put("$m3.ModalBottomSheet", "OrbitBottomSheet or ActionSheet")
        put("$m3.rememberModalBottomSheetState", "OrbitBottomSheet")
        put("$m3.DropdownMenu", "ActionSheet")
        put("$m3.DropdownMenuItem", "SheetAction")
        put("$m3.Switch", "OrbitSwitch")
        put("$m3.Checkbox", "OrbitSwitch or OrbitFilterChip")
        put("$m3.Slider", "OrbitSlider")
        put("$m3.HorizontalDivider", "OrbitDivider")
        put("$m3.Divider", "OrbitDivider")
        put("$m3.Badge", "OrbitBadgedBox")
        put("$m3.BadgedBox", "OrbitBadgedBox")
        put("$m3.Tab", "OrbitTabRow")
        put("$m3.TabRow", "OrbitTabRow")
        put("$m3.PrimaryTabRow", "OrbitTabRow")
        put("$m3.ScrollableTabRow", "OrbitTabRow")
        put("$m3.PrimaryScrollableTabRow", "OrbitTabRow")
        put("$m3.SegmentedButton", "OrbitChoiceGroup")
        put("$m3.SingleChoiceSegmentedButtonRow", "OrbitChoiceGroup")
        put("$m3.MultiChoiceSegmentedButtonRow", "OrbitChoiceGroup")
        put("$m3.SegmentedButtonDefaults", "OrbitChoiceGroup")
        put("$m3.ToggleButton", "OrbitChoiceGroup")
        put("$m3.ButtonGroupDefaults", "OrbitChoiceGroup")
        put("$m3.LoadingIndicator", "OrbitLoadingIndicator, OrbitLoadingRow or LoadingState")
        put("$m3.CircularProgressIndicator", "OrbitLoadingIndicator")
        put("$m3.LinearProgressIndicator", "OrbitProgressBar")
        put("$m3.LinearWavyProgressIndicator", "OrbitProgressBar")
        put("$m3.pulltorefresh.PullToRefreshBox", "OrbitPullToRefresh")
        put("$m3.pulltorefresh.PullToRefreshDefaults", "OrbitPullToRefresh")
        put("$m3.pulltorefresh.rememberPullToRefreshState", "OrbitPullToRefresh")
        // A star import would hide every name above from this check.
        put("$m3.*", "explicit imports")
        put("$m3.pulltorefresh.*", "OrbitPullToRefresh")
    }

    private val import = Regex("""^\s*import\s+([\w.*]+)(\s+as\s+\w+)?\s*(//.*)?$""")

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
