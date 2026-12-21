package com.jassycliq.orbit.feature.media

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.rememberShareText
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.toast_link_copied
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.media.AllowRotation
import com.jassycliq.orbit.core.media.shareableMediaUrl
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/**
 * Apollo-style media viewer: swipe sideways through albums, pinch or double-tap to zoom, and flick up or
 * down to dismiss (the backdrop fades with the drag; a short flick springs back). Videos and GIFs play
 * inline, picking up where the feed left them. A flick carries the media off screen before the viewer closes.
 */
@CircuitInject(MediaViewerScreen::class, AppScope::class)
@Composable
fun MediaViewerUi(state: MediaViewerState, modifier: Modifier = Modifier) {
    val pager = rememberPagerState(initialPage = state.startIndex.coerceIn(0, (state.items.size - 1).coerceAtLeast(0))) { state.items.size }
    val dismissOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var heightPx by remember { mutableStateOf(1f) }
    // Smart Rotation Lock keeps the app in portrait, but media follows the device into landscape.
    AllowRotation()
    // Apollo's opening: the media zooms out of the tapped thumbnail while the backdrop fades in. It runs
    // once per viewer, not again after rotation or process death.
    var opened by rememberSaveable { mutableStateOf(false) }
    val opening = remember { Animatable(if (opened) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!opened) {
            opening.animateTo(1f, spring(dampingRatio = OPEN_DAMPING, stiffness = OPEN_STIFFNESS))
            opened = true
        }
    }
    var windowPosition by remember { mutableStateOf(Offset.Zero) }
    val origin = state.origin?.let { Rect(Offset(it.left, it.top) - windowPosition, Size(it.width, it.height)) }
    var zoomed by remember { mutableStateOf(false) }
    // "Show Controls When Opened": chrome (and video controls) start visible; a tap toggles them.
    var chromeVisible by remember { mutableStateOf(true) }
    // The chosen playback speed sticks for the rest of this viewer session, across pages.
    var speed by rememberSaveable { mutableFloatStateOf(1f) }
    var unmuteRequests by remember { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val share = rememberShareText()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(MediaViewerEvent.MessageShown)
        }
    }
    fun shareLink(item: MediaItem) {
        if (share(shareableMediaUrl(item.url))) scope.launch { snackbar.showSnackbar(getString(DsRes.string.toast_link_copied)) }
    }
    val progress = (abs(dismissOffset.value) / (heightPx * 0.5f)).coerceIn(0f, 1f)
    // A flick past the threshold keeps the media moving off screen with the finger's velocity while the
    // backdrop fades out, then the viewer closes. Releasing short of it springs back.
    var exitFrom by remember { mutableStateOf<Float?>(null) }
    val exitFade = exitFrom?.let { from ->
        ((abs(dismissOffset.value) - abs(from)) / (heightPx - abs(from)).coerceAtLeast(1f)).coerceIn(0f, 1f)
    } ?: 0f
    val settle = OrbitMotion.defaultSpatial<Float>()
    val flyOut = OrbitMotion.fastSpatial<Float>()
    fun dismissWithFling(velocity: Float) {
        val direction = when {
            abs(velocity) > DISMISS_VELOCITY / 4 -> sign(velocity)
            dismissOffset.value != 0f -> sign(dismissOffset.value)
            else -> 1f
        }
        exitFrom = dismissOffset.value
        scope.launch {
            // Bounded at the screen edge, so the spring ends the moment the media has left the screen.
            dismissOffset.updateBounds(-heightPx, heightPx)
            dismissOffset.animateTo(direction * heightPx, flyOut, initialVelocity = velocity)
            state.eventSink(MediaViewerEvent.Dismiss)
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned {
                heightPx = it.size.height.toFloat()
                windowPosition = it.positionInWindow()
            }
            // Volume up unmutes the current video; the key still reaches the system to change the volume.
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.VolumeUp) unmuteRequests++
                false
            }
            .focusRequester(focus)
            .focusable()
            .drawBehind { drawRect(Color.Black, alpha = (1f - progress * 0.85f) * (1f - exitFade) * opening.value) }
            .draggable(
                orientation = Orientation.Vertical,
                enabled = !zoomed && exitFrom == null,
                state = rememberDraggableState { delta -> scope.launch { dismissOffset.snapTo(dismissOffset.value + delta) } },
                onDragStopped = { velocity ->
                    if (abs(dismissOffset.value) > heightPx * DISMISS_FRACTION || abs(velocity) > DISMISS_VELOCITY) {
                        dismissWithFling(velocity)
                    } else {
                        scope.launch { dismissOffset.animateTo(0f, settle, initialVelocity = velocity) }
                    }
                },
            ),
    ) {
        val pageModifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, dismissOffset.value.roundToInt()) }
            .zoomFromThumbnail(origin, openingAspect(state)) { opening.value }
        if (state.items.isEmpty()) {
            HostedPlaceholder(state, pageModifier)
        }
        HorizontalPager(
            state = pager,
            userScrollEnabled = !zoomed,
            beyondViewportPageCount = 1,
            modifier = pageModifier,
        ) { page ->
            MediaPage(
                item = state.items[page],
                active = page == pager.currentPage,
                controlsVisible = chromeVisible && progress < 0.2f,
                speed = speed,
                onSpeedChange = { speed = it },
                onZoomChanged = { if (page == pager.currentPage) zoomed = it },
                unmuteRequests = unmuteRequests,
                onSave = { state.eventSink(MediaViewerEvent.Save(listOf(state.items[page]))) },
                onShare = { shareLink(state.items[page]) },
                onTap = { chromeVisible = !chromeVisible },
            )
        }
        if (chromeVisible && progress < 0.2f && opening.value > CHROME_AFTER_OPENING) {
            ViewerChrome(
                current = pager.currentPage,
                count = state.items.size,
                item = state.items.getOrNull(pager.currentPage),
                hasComments = state.hasComments,
                isSaving = state.isSaving,
                onClose = { state.eventSink(MediaViewerEvent.Dismiss) },
                onComments = { state.eventSink(MediaViewerEvent.OpenComments) },
                onSave = { state.items.getOrNull(pager.currentPage)?.let { state.eventSink(MediaViewerEvent.Save(listOf(it))) } },
                onSaveAll = { state.eventSink(MediaViewerEvent.Save(state.items)) },
                onShare = { state.items.getOrNull(pager.currentPage)?.let(::shareLink) },
            )
        }
        // Apollo's "Saved!" banner, above the video controls and the Comments button.
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 128.dp))
    }
}

/** The opening zoom's shape: the media's own aspect (or the hosted media's cover) when known. */
private fun openingAspect(state: MediaViewerState): Float? {
    val item = state.items.getOrNull(state.startIndex)
    val (w, h) = when {
        item != null -> item.width to item.height
        state.hosted != null -> state.hosted.coverWidth to state.hosted.coverHeight
        else -> 0 to 0
    }
    return if (w > 0 && h > 0) w.toFloat() / h else null
}

private const val OPEN_DAMPING = 0.9f
private const val OPEN_STIFFNESS = 500f
private const val CHROME_AFTER_OPENING = 0.95f
private const val DISMISS_FRACTION = 0.18f
private const val DISMISS_VELOCITY = 2_500f
