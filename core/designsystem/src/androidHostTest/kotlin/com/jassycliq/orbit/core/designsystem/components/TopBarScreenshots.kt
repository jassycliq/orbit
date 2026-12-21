package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.TopAppBarDefaults // ds-wrapper
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import kotlinx.coroutines.flow.first
import org.junit.Test

/**
 * The large top bar at rest and part-way through collapsing: the title travels from the big row into the
 * toolbar row as one copy (shrinking as it goes) instead of two copies crossfading. Also with a subtitle and
 * the tappable ▾ title the feed uses.
 */
class TopBarScreenshots : ScreenshotTest() {
    @Test
    fun collapsing() = snapshot("top_bar_collapsing", content = { Bars(subtitle = null, tappable = false) })

    @Test
    fun collapsingWithSubtitle() = snapshot("top_bar_collapsing_subtitle", dark = true, content = { Bars(subtitle = "Hot", tappable = true) })

    @Composable
    private fun Bars(subtitle: String?, tappable: Boolean) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                CollapsedBar(fraction, subtitle, tappable)
            }
        }
    }

    @Composable
    private fun CollapsedBar(fraction: Float, subtitle: String?, tappable: Boolean) {
        val state = rememberTopAppBarState()
        val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state)
        LaunchedEffect(fraction) {
            // The bar measures how far it can collapse on its first layout; collapse it that far times fraction.
            val limit = snapshotFlow { state.heightOffsetLimit }.first { it < 0f && it > -Float.MAX_VALUE }
            state.heightOffset = limit * fraction
        }
        OrbitTopBar(
            title = if (tappable) "Popular" else "Settings",
            subtitle = subtitle,
            size = OrbitTopBarSize.Large,
            onNavigate = {},
            onTitleClick = if (tappable) ({}) else null,
            scrollBehavior = scroll,
        )
    }
}
