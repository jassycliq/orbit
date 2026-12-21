package com.jassycliq.orbit.core.navigation

import androidx.compose.runtime.Composable

@Composable
actual fun ProvideNavigationBackDispatcher(content: @Composable () -> Unit) = content()
