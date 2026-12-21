package com.jassycliq.orbit.core.navigation

import androidx.compose.runtime.Composable

/**
 * Makes sure a `NavigationEventDispatcherOwner` exists for Circuit's predictive-back handling. On Android
 * it bridges the activity's OnBackPressedDispatcher; other platforms pass through.
 */
@Composable
expect fun ProvideNavigationBackDispatcher(content: @Composable () -> Unit)
