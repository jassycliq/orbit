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
        // Everything else a screen is built from (Orbit*.kt in :core:designsystem components). Kept raw on
        // purpose: MaterialTheme (colors, type, shapes), Text, Icon, Surface (a plain shaped container),
        // Snackbar state types, and the adaptive navigation scaffold.
        val m3 = "androidx.compose.material3"
        put("$m3.Scaffold", "OrbitScaffold")
        put("$m3.SnackbarHost", "OrbitScaffold(snackbar = ...) or OrbitSnackbarHost")
        put("$m3.TopAppBar", "OrbitTopBar")
        put("$m3.CenterAlignedTopAppBar", "OrbitTopBar")
        put("$m3.MediumTopAppBar", "OrbitTopBar")
        put("$m3.LargeTopAppBar", "OrbitTopBar(size = Large)")
        put("$m3.MediumFlexibleTopAppBar", "OrbitTopBar")
        put("$m3.LargeFlexibleTopAppBar", "OrbitTopBar(size = Large)")
        put("$m3.TwoRowsTopAppBar", "OrbitTopBar(size = Large)")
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
        put("$m3.Slider", "OrbitScrubBar")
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
        // Shared element host: keeps flights out of sheets, dialogs and popups (SharedElements.kt).
        put("com.slack.circuit.sharedelements.SharedElementTransitionLayout", "OrbitSharedElementLayout")
        // Two-pane screens: back closes the detail pane before it leaves the screen (OrbitListDetail.kt).
        val adaptive = "androidx.compose.material3.adaptive"
        put("$adaptive.layout.ListDetailPaneScaffold", "OrbitListDetail")
        put("$adaptive.navigation.NavigableListDetailPaneScaffold", "OrbitListDetail")
        put("$adaptive.navigation.rememberListDetailPaneScaffoldNavigator", "OrbitListDetail")
        put("$adaptive.layout.*", "OrbitListDetail")
        put("$adaptive.navigation.*", "OrbitListDetail")
        // A star import would hide every name above from this check.
        put("$m3.*", "explicit imports")
        put("$m3.pulltorefresh.*", "OrbitPullToRefresh")
    }
}
