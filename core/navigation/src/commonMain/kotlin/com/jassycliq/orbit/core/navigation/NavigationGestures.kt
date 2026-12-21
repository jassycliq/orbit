package com.jassycliq.orbit.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether full-width back/forward swipes are on (off with Apollo's "Disable Navigation Gestures"). System back
 * and predictive back work either way. Provided at the app root from settings.
 */
val LocalNavigationGestures = staticCompositionLocalOf { true }
