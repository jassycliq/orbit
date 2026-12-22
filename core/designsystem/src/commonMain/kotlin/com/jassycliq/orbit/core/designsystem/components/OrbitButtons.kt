package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button // ds-wrapper
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton // ds-wrapper
import androidx.compose.material3.FilledTonalButton // ds-wrapper
import androidx.compose.material3.FilledTonalIconButton // ds-wrapper
import androidx.compose.material3.IconButton // ds-wrapper
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton // ds-wrapper
import androidx.compose.material3.TextButton // ds-wrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.state_loading
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import org.jetbrains.compose.resources.stringResource

/*
 * Orbit's buttons: the Material 3 Expressive buttons with two behaviors every feature gets for free.
 *
 * - throttleFirst on the click (see [rememberThrottleFirst]), so a double tap sends, opens or submits once.
 * - `loading`: while the action the button started is running, its label or icon dims and light sweeps across it
 *   ([loadingShimmer]). Nothing is added or swapped, the button keeps its size, color and place, taps are ignored,
 *   and TalkBack reads "Loading". Never swap a button for an indicator instead. Use it for actions that wait on the network (send, submit, sign in, retry);
 *   skip it for instant ones (navigation, toggles, dialogs that just close).
 *
 * Features use these instead of the material3 buttons; the `design-system-imports` compile check fails
 * the build on a raw one.
 */

@Composable
fun OrbitButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = rememberLoadingClick(loading, onClick),
        modifier = modifier.loadingSemantics(loading),
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        colors = colors,
        content = { LoadingContent(loading, content) },
    )
}

@Composable
fun OrbitFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    FilledTonalButton(
        onClick = rememberLoadingClick(loading, onClick),
        modifier = modifier.loadingSemantics(loading),
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        content = { LoadingContent(loading, content) },
    )
}

@Composable
fun OrbitOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = rememberLoadingClick(loading, onClick),
        modifier = modifier.loadingSemantics(loading),
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        content = { LoadingContent(loading, content) },
    )
}

@Composable
fun OrbitTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = rememberLoadingClick(loading, onClick),
        modifier = modifier.loadingSemantics(loading),
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        colors = colors,
        content = { LoadingContent(loading, content) },
    )
}

@Composable
fun OrbitIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = rememberLoadingClick(loading, onClick),
        modifier = modifier.loadingSemantics(loading),
        enabled = enabled,
        colors = colors,
        content = { LoadingContent(loading, content = { content() }) },
    )
}

/** What an [OrbitGlassIconButton] is made of: darkened glass straight on a picture, or lit glass where a scrim darkens it already. */
enum class OrbitGlass(val color: Color) {
    Dark(Color.Black.copy(alpha = 0.45f)),
    Lit(Color.White.copy(alpha = 0.18f)),
}

/** A white icon on a see-through circle, for controls over media: the picture stays the color of the screen. */
@Composable
fun OrbitGlassIconButton(
    onClick: () -> Unit,
    glass: OrbitGlass,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.touchTarget,
    loading: Boolean = false,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = rememberLoadingClick(loading, onClick),
        modifier = modifier.size(size).loadingSemantics(loading),
        colors = IconButtonDefaults.iconButtonColors(containerColor = glass.color, contentColor = Color.White),
        shape = CircleShape,
        content = { LoadingContent(loading, content = { content() }) },
    )
}

@Composable
fun OrbitFilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable () -> Unit,
) {
    FilledTonalIconButton(
        onClick = rememberLoadingClick(loading, onClick),
        modifier = modifier.loadingSemantics(loading),
        enabled = enabled,
        content = { LoadingContent(loading, content = { content() }) },
    )
}

/** Extended FAB; while [loading] its icon and label shimmer together. */
@Composable
fun OrbitExtendedFab(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    loading: Boolean = false,
) {
    ExtendedFloatingActionButton(
        onClick = rememberLoadingClick(loading, onClick),
        icon = { LoadingContent(loading, content = { icon() }) },
        text = { LoadingContent(loading, content = { text() }) },
        modifier = modifier.loadingSemantics(loading),
        expanded = expanded,
    )
}

/** Throttled click that does nothing while the button's last action is still running. */
@Composable
private fun rememberLoadingClick(loading: Boolean, onClick: () -> Unit): () -> Unit {
    val throttled = rememberThrottleFirst(onClick)
    return if (loading) NoOp else throttled
}

private val NoOp: () -> Unit = {}

@Composable
private fun Modifier.loadingSemantics(loading: Boolean): Modifier {
    if (!loading) return this
    val label = stringResource(Res.string.state_loading)
    return semantics { stateDescription = label }
}

/** The button's own content, with [loadingShimmer] over it while [loading]; nothing is added, so the button can't change size. */
@Composable
private fun LoadingContent(loading: Boolean, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.loadingShimmer(loading), verticalAlignment = Alignment.CenterVertically, content = content)
}

/**
 * Dims what it's on while [loading] and sweeps it back to full strength from start to end, over and over. It only
 * masks the content's own pixels, so it needs no color and works on any container. With animations off the content
 * just stays dim.
 */
@Composable
private fun Modifier.loadingShimmer(loading: Boolean): Modifier {
    val strength = animateFloatAsState(if (loading) 1f else 0f, OrbitMotion.fastEffects(), label = "loadingShimmer")
    // Idle buttons (all of them, nearly all the time) run no loop and draw without an extra layer.
    val showing by remember { derivedStateOf { strength.value > 0f } }
    if (!loading && !showing) return this
    val sweep = rememberInfiniteTransition(label = "loadingShimmer")
        .animateFloat(0f, 1f, OrbitMotion.loadingSweep(), label = "loadingShimmerSweep")
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val band = maxOf(size.width * SHIMMER_BAND_FRACTION, Dimens.shimmerBandMin.toPx())
        val progress = if (layoutDirection == LayoutDirection.Rtl) 1f - sweep.value else sweep.value
        // Starts and ends just outside the content, so the loop has no visible seam.
        val center = -band + (size.width + 2 * band) * progress
        val dimmed = Color.Black.copy(alpha = 1f - (1f - SHIMMER_DIMMED_ALPHA) * strength.value)
        drawRect(
            Brush.linearGradient(
                listOf(dimmed, Color.Black, dimmed),
                start = Offset(center - band, 0f),
                end = Offset(center + band, size.height * SHIMMER_SLANT),
            ),
            blendMode = BlendMode.DstIn,
        )
    }
}

/** Half the light's width, relative to the content. */
private const val SHIMMER_BAND_FRACTION = 0.55f
private const val SHIMMER_DIMMED_ALPHA = 0.4f
private const val SHIMMER_SLANT = 0.35f
