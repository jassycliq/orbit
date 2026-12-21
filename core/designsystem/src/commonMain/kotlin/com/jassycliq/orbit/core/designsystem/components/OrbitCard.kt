package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card // ds-wrapper
import androidx.compose.material3.CardDefaults // ds-wrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Container tones for an [OrbitCard], from the surface-container ladder up to the accent. */
enum class OrbitCardTone { Low, Default, High, Accent }

/** Orbit's card: a filled, rounded container whose color comes from a [tone] rather than a literal. */
@Composable
fun OrbitCard(
    modifier: Modifier = Modifier,
    tone: OrbitCardTone = OrbitCardTone.Default,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = tone.container()), content = content)
}

@Composable
private fun OrbitCardTone.container(): Color = when (this) {
    OrbitCardTone.Low -> MaterialTheme.colorScheme.surfaceContainerLow
    OrbitCardTone.Default -> MaterialTheme.colorScheme.surfaceContainerHighest
    OrbitCardTone.High -> MaterialTheme.colorScheme.surfaceContainerHigh
    OrbitCardTone.Accent -> MaterialTheme.colorScheme.primaryContainer
}
