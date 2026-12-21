package com.jassycliq.orbit.core.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingIndicator
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingSize
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import kotlinx.coroutines.delay

/**
 * The indicator over media that is still [loading], once that has taken long enough to notice. A video that starts
 * right away goes straight from its poster to playing, without a spinner flashing by.
 */
@Composable
fun MediaLoadingIndicator(loading: Boolean, modifier: Modifier = Modifier, size: OrbitLoadingSize = OrbitLoadingSize.Inline) {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        slow = false
        if (loading) {
            delay(NOTICEABLE_WAIT_MS)
            slow = true
        }
    }
    AnimatedVisibility(
        visible = loading && slow,
        modifier = modifier,
        enter = fadeIn(OrbitMotion.defaultEffects()),
        exit = fadeOut(OrbitMotion.fastEffects()),
        content = { OrbitLoadingIndicator(size = size) },
    )
}

private const val NOTICEABLE_WAIT_MS = 600L
