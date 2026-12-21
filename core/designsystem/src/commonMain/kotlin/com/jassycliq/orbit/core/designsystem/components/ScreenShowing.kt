package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.runtime.Composable
import com.slack.circuit.foundation.LocalRecordLifecycle
import com.slack.circuit.runtime.ExperimentalCircuitApi

/**
 * True while this screen is the one on show: false for a screen that stays composed under another (the
 * feed under the media viewer) or a tab's screen behind the one on top. Things that play or listen (inline
 * video, shortcuts, scroll-to-top) should hold off while it's false.
 */
@OptIn(ExperimentalCircuitApi::class)
val isScreenShowing: Boolean
    @Composable get() = LocalRecordLifecycle.current.let { it.isActive && it.isVisible }
