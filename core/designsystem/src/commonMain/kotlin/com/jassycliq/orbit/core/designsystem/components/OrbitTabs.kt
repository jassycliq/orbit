package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import kotlinx.coroutines.launch

/**
 * A scrolling row of tabs (profile sections) with a plain underline under the selected label. On a tap the
 * underline stretches to the new tab, its leading edge a touch ahead of the trailing one, and each label's
 * color follows the underline across it instead of fading on its own. Tabs are switched often, so there's no
 * wiggle: the move only shows where you went.
 */
@Composable
fun <T> OrbitTabRow(
    tabs: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)
    val indicator = remember(tabs.size) { SlidingIndicator(tabs.size) }
    val scroll = rememberScrollState()
    val leadSpec = OrbitMotion.fastSpatial<Float>()
    val trailSpec = remember(leadSpec) { leadSpec.trailing() }
    val scrollSpec = OrbitMotion.defaultSpatial<Float>()
    val density = LocalDensity.current
    val edge = with(density) { Dimens.pagePadding.toPx() }
    val labelInset = with(density) { Dimens.space16.toPx() }
    LaunchedEffect(indicator, selectedIndex, indicator.measured) {
        if (!indicator.measured) return@LaunchedEffect
        val animate = indicator.left.value != indicator.right.value
        launch { indicator.reveal(selectedIndex, scroll, edge, scrollSpec, animate) }
        indicator.moveTo(selectedIndex, leadSpec, trailSpec)
    }
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().background(colors.surface)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(horizontal = Dimens.pagePadding)
                .drawBehind {
                    if (!indicator.measured) return@drawBehind
                    val height = Dimens.tabIndicatorHeight.toPx()
                    val left = indicator.left.value.coerceIn(0f, indicator.total)
                    val right = indicator.right.value.coerceIn(left, indicator.total)
                    // Only the top corners are rounded: draw a taller pill and clip it at the bottom.
                    clipRect(top = size.height - height) {
                        drawRoundRect(
                            color = colors.primary,
                            topLeft = Offset(left, size.height - height),
                            size = Size(right - left, height * 2),
                            cornerRadius = CornerRadius(height),
                        )
                    }
                }
                .selectableGroup(),
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = Dimens.touchTarget)
                        // The underline spans the label, not the padded tab.
                        .onPlaced { indicator.place(index, it.positionInParent().x + labelInset, it.size.width - 2 * labelInset) }
                        .semantics { this.selected = isSelected }
                        .throttledClickable(role = Role.Tab, onClick = { onSelect(tab) })
                        .padding(horizontal = Dimens.space16),
                ) {
                    Text(
                        label(tab),
                        color = lerp(colors.onSurfaceVariant, colors.primary, indicator.coverage(index, isSelected)),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        OrbitDivider()
    }
}

/**
 * The trailing edge's spring: the same damping as [this] but a little softer, so the edges move nearly
 * together and the underline only stretches slightly on the way.
 */
private fun AnimationSpec<Float>.trailing(): AnimationSpec<Float> =
    (this as? SpringSpec<Float>)?.let { spring(dampingRatio = it.dampingRatio, stiffness = it.stiffness * TrailStiffness) } ?: this

private const val TrailStiffness = 0.7f
