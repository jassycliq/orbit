package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearWavyProgressIndicator // ds-wrapper
import androidx.compose.material3.LoadingIndicator // ds-wrapper
import androidx.compose.material3.pulltorefresh.PullToRefreshBox // ds-wrapper
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults // ds-wrapper
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState // ds-wrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.jassycliq.orbit.core.designsystem.theme.Dimens

/** Sizes for [OrbitLoadingIndicator]: in place of an icon, inside a row or footer, or filling an area. */
enum class OrbitLoadingSize(val size: Dp) {
    Icon(Dimens.icon),
    Inline(Dimens.loadingIndicatorInline),
    Large(Dimens.loadingIndicator),
}

/** M3 Expressive's morphing loading indicator at one of Orbit's sizes. Full-area loading uses [LoadingState]. */
@Composable
fun OrbitLoadingIndicator(modifier: Modifier = Modifier, size: OrbitLoadingSize = OrbitLoadingSize.Inline) {
    LoadingIndicator(modifier.size(size.size))
}

/** A list footer or placeholder row with a centered indicator (loading the next page). */
@Composable
fun OrbitLoadingRow(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().padding(Dimens.space16),
        contentAlignment = Alignment.Center,
        content = { OrbitLoadingIndicator() },
    )
}

/** An indeterminate wavy bar, for work that runs above content that stays usable (search). */
@Composable
fun OrbitProgressBar(modifier: Modifier = Modifier) {
    LinearWavyProgressIndicator(modifier.fillMaxWidth())
}

/** A determinate wavy bar; [progress] runs from 0 to 1. */
@Composable
fun OrbitProgressBar(progress: () -> Float, modifier: Modifier = Modifier) {
    LinearWavyProgressIndicator(progress = progress, modifier = modifier.fillMaxWidth())
}

/**
 * Pull to refresh with the expressive loading indicator, centered over content capped at a readable width.
 * In an [OrbitBottomSheet] a pull down belongs to the sheet (it collapses or closes it), so it never refreshes
 * there; the indicator still shows a refresh started another way.
 */
@Composable
fun OrbitPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        contentAlignment = Alignment.TopCenter,
        enabled = LocalPullToRefreshAllowed.current,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        content = content,
    )
}

/** False inside a sheet, whose own drag a pull to refresh would take. */
internal val LocalPullToRefreshAllowed = staticCompositionLocalOf { true }
