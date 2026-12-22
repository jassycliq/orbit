package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold // ds-wrapper
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldDefaults
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.MutableThreePaneScaffoldState
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.layout.calculateThreePaneScaffoldValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.keyboard.KeyCommandHandler
import com.jassycliq.orbit.core.keyboard.ListCommands
import com.jassycliq.orbit.core.keyboard.NestedKeyCommands
import com.jassycliq.orbit.core.keyboard.keyboardPane
import com.jassycliq.orbit.core.navigation.LocalCarriedState
import com.jassycliq.orbit.core.navigation.LocalOpenDetail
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
 * finger, and flies home from there) and the keyboard's Back all call [onCloseDetail], and only then do they reach the tab's stack. Something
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
    // Both panes show whenever there's room for two. A new scaffold state for each layout, rather than one that moves
    // between them: that would animate by itself, a frame late and on top of the fold's own motion ([FoldMotion]).
    val scaffoldState = remember(twoPane) {
        MutableThreePaneScaffoldState(
            calculateThreePaneScaffoldValue(
                maxHorizontalPartitions = directive.maxHorizontalPartitions,
                adaptStrategies = ListDetailPaneScaffoldDefaults.adaptStrategies(),
                currentDestination = ThreePaneScaffoldDestinationItem<Nothing>(ListDetailPaneScaffoldRole.List),
            ),
        )
    }
    val detailKey = detail?.let(contentKey)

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
            scaffoldState = scaffoldState,
            listPane = { AnimatedPane(modifier = Modifier.keyboardPane(), content = { list(twoPane) }) },
            detailPane = {
                AnimatedPane(modifier = Modifier.foldPane().keyboardPane()) {
                    // The detail's keys (paging, Find in Comments) go to the pane, then Back closes it; ↓/↑ and
                    // Return stay with the list beside it.
                    NestedKeyCommands(leaveToParents = ListCommands) {
                        KeyCommandHandler { command -> command == KeyCommand.Back && closes && true.also { onCloseDetail?.invoke() } }
                        NestedKeyCommands {
                            // The empty pane's color, so that's what a shrinking detail uncovers.
                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
                                DetailPaneContent(detail, contentKey = { shown -> shown?.let(contentKey) }) { shown ->
                                    if (shown != null) {
                                        // What it has loaded goes with it when folding turns it into a page.
                                        val openDetail = LocalOpenDetail.current
                                        val carried = remember { openDetail?.carried }
                                        val open = contentKey(shown) == detailKey
                                        val fraction = closePreviewFraction(preview.takeIf { open })
                                        val flown = detailFlown()
                                        val shrink = remember(fraction, flown) { DetailPreview(fraction, flown) }
                                        Box(
                                            Modifier.closePreview(shrink),
                                            content = {
                                                CompositionLocalProvider(
                                                    LocalDetailPreview provides shrink,
                                                    LocalCarriedState provides carried,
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
 * preview it left with, so it flies home from where the finger let go instead of growing back first.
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

/** How a back gesture has shrunk a detail, for the detail itself and for the flight home that starts from there. */
@Stable
internal class DetailPreview(private val fraction: State<Float>, private val flown: State<Float>) {
    val scale: Float get() = 1f - (1f - PREVIEW_SCALE) * fraction.value

    /** The radius of its corners, before [scale]. */
    val corner: Dp get() = PreviewCorner * fraction.value

    /**
     * What's left of it on the way home. Compose flies elements in terms of the layout, which knows nothing of the
     * shrinking: all of it is there at takeoff, so the flight leaves from just where the finger let go, and none at landing.
     */
    val flightScale: Float get() = scale + (1f - scale) * flown.value

    /** The detail before it's shrunk, around its center. */
    var place: LayoutCoordinates? = null
}

/**
 * Shrinks the detail under a back gesture. Only in what it draws: a layer's scale would count in where its elements
 * are, but not in their size, so whatever laid out while the detail was held would take off from beside its place.
 */
private fun Modifier.closePreview(preview: DetailPreview): Modifier {
    val outline = Path()
    return onPlaced { preview.place = it }.drawWithContent {
        if (preview.scale == 1f) {
            drawContent()
        } else {
            outline.rewind()
            outline.addRoundRect(RoundRect(size.toRect(), CornerRadius(preview.corner.toPx())))
            scale(preview.scale) { clipPath(outline) { this@drawWithContent.drawContent() } }
        }
        // Its own layer, so the detail isn't drawn again for each step of the finger.
    }.graphicsLayer()
}

/** Material's predictive back: the closing surface shrinks to 90% and its corners round. */
private const val PREVIEW_SCALE = 0.9f
private val PreviewCorner = 28.dp
