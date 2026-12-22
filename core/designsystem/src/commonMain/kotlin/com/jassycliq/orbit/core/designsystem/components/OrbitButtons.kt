package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.LoadingIndicator // ds-wrapper
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton // ds-wrapper
import androidx.compose.material3.TextButton // ds-wrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.state_loading
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.designsystem.theme.OrbitPopVisibility
import org.jetbrains.compose.resources.stringResource

/*
 * Orbit's buttons: the Material 3 Expressive buttons with two behaviors every feature gets for free.
 *
 * - throttleFirst on the click (see [rememberThrottleFirst]), so a double tap sends, opens or submits once.
 * - `loading`: while the action the button started is running, its content fades out under a small
 *   LoadingIndicator in the content color, the button keeps its size, color and place, taps are ignored,
 *   and TalkBack reads "Loading". Use it for actions that wait on the network (send, submit, sign in, retry);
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

/** Extended FAB; while [loading] the icon slot shows the indicator and the label stays. */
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
        text = text,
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

/** The button's own content, faded out under an indicator while [loading]; the slot keeps its size. */
@Composable
private fun LoadingContent(loading: Boolean, content: @Composable RowScope.() -> Unit) {
    val contentAlpha by animateFloatAsState(if (loading) 0f else 1f, OrbitMotion.fastEffects(), label = "buttonContent")
    Box(contentAlignment = Alignment.Center) {
        Row(Modifier.graphicsLayer { alpha = contentAlpha }, verticalAlignment = Alignment.CenterVertically, content = content)
        // The indicator grows out of the content it replaces, so the button reads as one thing changing state.
        val indicatorColor = LocalContentColor.current
        OrbitPopVisibility(visible = loading, fast = true, content = { LoadingIndicator(Modifier.size(Dimens.buttonIndicator), color = indicatorColor) })
    }
}
