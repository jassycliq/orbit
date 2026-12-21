package com.jassycliq.orbit.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.slack.circuit.foundation.internal.PredictiveBackEventHandler
import com.slack.circuit.runtime.InternalCircuitApi

/**
 * Handles system back (and predictive back's completion) while [enabled], through the same navigation
 * event dispatcher Circuit's navigation uses, so it takes part in the same ordering: a handler composed
 * deeper (a pushed screen's decoration) wins over this one while both are enabled.
 */
@OptIn(InternalCircuitApi::class)
@Composable
fun OrbitBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val currentOnBack by rememberUpdatedState(onBack)
    PredictiveBackEventHandler(
        isEnabled = enabled,
        onBackProgress = { _, _ -> },
        onBackCancelled = {},
        onBackCompleted = { currentOnBack() },
    )
}
