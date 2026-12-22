package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.runtime.State
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold // ds-wrapper
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator // ds-wrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.keyboard.KeyCommandHandler
import com.jassycliq.orbit.core.keyboard.ListCommands
import com.jassycliq.orbit.core.keyboard.NestedKeyCommands
import com.jassycliq.orbit.core.keyboard.keyboardPane
import com.jassycliq.orbit.core.navigation.OrbitBackHandler
import com.slack.circuit.foundation.LocalRecordLifecycle

/**
 * A list that opens its items in a pane beside it on expanded windows (tablets, wide foldables, desktop), the way
 * Apollo's iPad split view does, and is just the list elsewhere (the screen then opens items as screens of their
 * own). Fold-aware via the hinge policy in the pane directive. [list] is told which one it is.
 *
 * [detail] is what's open in the pane, or null: then the pane shows [emptyText]. Each new one crossfades in with
 * its shared elements ([DetailPaneContent]); [contentKey] says when it's another item.
 *
 * Back belongs to the open detail first: system back, a predictive back gesture (the pane shrinks under the
 * finger) and the keyboard's Back all call [onCloseDetail], and only then do they reach the tab's stack. Something
 * open inside the detail (Find in Comments) still goes before it. Null means the pane is never empty, so it has
 * nothing to close and back goes straight to the stack.
 */
@Composable
fun <T : Any> OrbitListDetail(
    detail: T?,
    onCloseDetail: (() -> Unit)?,
    modifier: Modifier = Modifier,
    emptyText: String = "",
    contentKey: (T) -> Any? = { it },
    list: @Composable (twoPane: Boolean) -> Unit,
    detailContent: @Composable (T) -> Unit,
) {
    val directive = orbitPaneDirective()
    val twoPane = directive.isTwoPane
    val paneNavigator = rememberListDetailPaneScaffoldNavigator(scaffoldDirective = directive)
    val detailKey = detail?.let(contentKey)
    LaunchedEffect(detailKey, twoPane) {
        if (detail != null && twoPane) {
            paneNavigator.navigateTo(ListDetailPaneScaffoldRole.Detail)
        } else if (paneNavigator.canNavigateBack()) {
            paneNavigator.navigateBack()
        }
    }

    // Registered before the panes, so a handler inside the detail wins over this one. Off while another screen is on
    // top: this one stays composed for the slide, and must not take that screen's back.
    val closes = onCloseDetail != null && detail != null && twoPane
    val preview = remember(detailKey) { ClosePreview() }
    OrbitBackHandler(
        enabled = closes && LocalRecordLifecycle.current.isActive,
        onProgress = preview::seekTo,
        onCancel = preview::release,
        onBack = { onCloseDetail?.invoke() },
    )

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ListDetailPaneScaffold(
            directive = directive,
            scaffoldState = paneNavigator.scaffoldState,
            listPane = { AnimatedPane(modifier = Modifier.keyboardPane(), content = { list(twoPane) }) },
            detailPane = {
                AnimatedPane(modifier = Modifier.keyboardPane()) {
                    // The detail's keys (paging, Find in Comments) go to the pane, then Back closes it; ↓/↑ and
                    // Return stay with the list beside it.
                    NestedKeyCommands(leaveToParents = ListCommands) {
                        KeyCommandHandler { command -> command == KeyCommand.Back && closes && true.also { onCloseDetail?.invoke() } }
                        NestedKeyCommands {
                            // The empty pane's color, so that's what a shrinking detail uncovers.
                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
                                DetailPaneContent(detail, contentKey = { shown -> shown?.let(contentKey) }) { shown ->
                                    if (shown != null) {
                                        val open = contentKey(shown) == detailKey
                                        val shrink = closePreviewFraction(preview.takeIf { open })
                                        Box(
                                            Modifier.closePreview(shrink),
                                            content = {
                                                CompositionLocalProvider(
                                                    LocalDetailShrunk provides remember(shrink) { { shrink.value > 0f } },
                                                    content = { detailContent(shown) },
                                                )
                                            },
                                        )
                                    } else {
                                        EmptyDetail(emptyText)
                                    }
                                }
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun EmptyDetail(text: String) {
    Box(
        Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
        content = { Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
    )
}

/** How far a back gesture has come toward closing one detail: 0 at rest, 1 at the end of the gesture. */
@Stable
private class ClosePreview {
    var progress by mutableFloatStateOf(0f)
        private set
    var held by mutableStateOf(false)
        private set

    fun seekTo(progress: Float) {
        held = true
        this.progress = progress
    }

    /** The gesture was given up: spring back to rest. */
    fun release() {
        held = false
        progress = 0f
    }
}

/**
 * How far a back gesture has shrunk the detail. [current] is null once the detail is on its way out: it then keeps the
 * preview it left with, so it fades from where the finger let go instead of growing back first.
 */
@Composable
private fun closePreviewFraction(current: ClosePreview?): State<Float> {
    var preview by remember { mutableStateOf(current) }
    if (current != null) preview = current
    return animateFloatAsState(
        targetValue = preview?.progress ?: 0f,
        animationSpec = if (preview?.held == true) snap() else OrbitMotion.defaultEffects(),
        label = "closePreview", // not-ui-text: animation label
    )
}

/** Shrinks the detail under a back gesture. */
private fun Modifier.closePreview(shrink: State<Float>): Modifier = graphicsLayer {
    val fraction = shrink.value
    val scale = 1f - (1f - PREVIEW_SCALE) * fraction
    scaleX = scale
    scaleY = scale
    clip = fraction > 0f
    shape = RoundedCornerShape(PreviewCorner * fraction)
}

/** Material's predictive back: the closing surface shrinks to 90% and its corners round. */
private const val PREVIEW_SCALE = 0.9f
private val PreviewCorner = 28.dp
