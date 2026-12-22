package com.jassycliq.orbit.feature.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import com.jassycliq.orbit.core.designsystem.components.drawAboveFlights
import com.jassycliq.orbit.core.designsystem.components.FlightPhase
import com.jassycliq.orbit.core.designsystem.components.MediaLook
import com.jassycliq.orbit.core.designsystem.components.OrbitSnackbarHost
import com.jassycliq.orbit.core.designsystem.components.currentMediaFlight
import com.jassycliq.orbit.core.designsystem.components.rememberFlightDrag
import com.jassycliq.orbit.core.designsystem.components.rememberFlightKey
import com.jassycliq.orbit.core.designsystem.components.rememberShareText
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.toast_link_copied
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.designsystem.theme.SystemBarIcons
import com.jassycliq.orbit.core.media.AllowRotation
import com.jassycliq.orbit.core.media.shareableMediaUrl
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.keyboard.KeyCommandHandler
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/**
 * Apollo-style media viewer: swipe sideways through albums, pinch to zoom, and flick up or down to
 * dismiss (the backdrop fades with the drag; a short flick springs back). Videos and GIFs play inline,
 * picking up where the feed left them. Media that came from a thumbnail shrinks toward it as it's dragged and
 * flies on into it when let go; anything else a flick carries off screen before the viewer closes.
 */
@CircuitInject(MediaViewerScreen::class, AppScope::class)
@Composable
fun MediaViewerUi(state: MediaViewerState, modifier: Modifier = Modifier) {
    val pager = rememberPagerState(initialPage = state.startIndex.coerceIn(0, (state.items.size - 1).coerceAtLeast(0))) { state.items.size }
    val dismissOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var heightPx by remember { mutableStateOf(1f) }
    var middle by remember { mutableStateOf(Offset.Zero) }
    // Everything about where the media is between its thumbnail and here comes from its flight.
    val flight = currentMediaFlight()
    val phase = flight.phase
    val closed = phase == FlightPhase.Landing || phase == FlightPhase.Landed
    // Smart Rotation Lock keeps the app in portrait, but media follows the device into landscape.
    if (!closed) AllowRotation()
    // Apollo's opening: the media flies out of the tapped thumbnail (a shared element) while the backdrop
    // fades in, and flies back into it on close. While it flies, it stands in for the pager's media.
    // An album's picture flies between here and its own tile. One without a tile goes home to the album's cover.
    var toCover by remember { mutableStateOf(false) }
    val sharedKey = rememberFlightKey(own = if (toCover) state.sharedKey else state.sharedKeyOf(pager.currentPage), shared = state.sharedKey)
    // A drag starts the same flight: the media shrinks toward its thumbnail under the finger, and goes on from there.
    val drag = rememberFlightDrag(sharedKey)
    val flying = sharedKey != null && phase != FlightPhase.Open
    var zoomed by remember { mutableStateOf(false) }
    // The flight takes the media as it's shown: zoomed in, or between two pages.
    var zoom by remember { mutableStateOf(PageZoom()) }
    SideEffect {
        flight.carry { MediaLook(zoom.scale, zoom.offset - Offset(pager.currentPageOffsetFraction * pager.layoutInfo.pageSize, 0f)) }
    }
    // "Show Controls When Opened": chrome (and video controls) start visible or hidden per the setting once
    // it loads; a tap toggles them.
    val playback = state.playback
    var chromeVisible by remember { mutableStateOf(false) }
    var chromeDecided by remember { mutableStateOf(false) }
    LaunchedEffect(playback) {
        if (playback != null && !chromeDecided) {
            chromeVisible = playback.showControls
            chromeDecided = true
        }
    }
    // Over a playing video the controls go by themselves. That fade is a little softer than the one after a tap: a tap
    // wants its answer at once, while this one shouldn't pull the eye off the video.
    val activity = remember { ViewerActivity() }
    var watching by remember { mutableStateOf(false) }
    var choosingSave by remember { mutableStateOf(false) }
    var timedOut by remember { mutableStateOf(false) }
    val controlsExit = if (timedOut) OrbitMotion.defaultEffects<Float>() else OrbitMotion.fastEffects()
    ControlsTimeout(
        running = chromeVisible && watching && !choosingSave && !state.isSaving,
        activity = activity,
        onTimeout = {
            timedOut = true
            chromeVisible = false
        },
    )
    // True while an album is being paged through and for a moment after.
    var paging by remember { mutableStateOf(false) }
    LaunchedEffect(pager) {
        snapshotFlow { pager.isScrollInProgress }.collectLatest { scrolling ->
            if (!scrolling) delay(PAGE_COUNT_MS)
            paging = scrolling
        }
    }
    // The chosen playback speed sticks for the rest of this viewer session, across pages.
    var speed by rememberSaveable { mutableFloatStateOf(1f) }
    var unmuteRequests by remember { mutableIntStateOf(0) }
    // A scrub clears the screen but for its bar, so the frame being looked for shows whole.
    var scrubbing by remember { mutableStateOf(false) }
    // What the chrome shows at the bottom (a caption, the linked post's toolbar); a video's controls sit on top of it.
    var chromeBottomPx by remember { mutableIntStateOf(0) }
    val controlsInset = with(LocalDensity.current) { if (chromeBottomPx == 0) 0.dp else chromeBottomPx.toDp() + Dimens.space16 }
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
    // Hardware keyboard: ←/→ (and ↓/↑) page through an album; back on the first page closes, as does Escape.
    // Return opens the comments.
    val pageSpec = OrbitMotion.defaultSpatial<Float>()
    // The viewer keeps taking input while its media flies in or out. `dismissing` also covers the stretch before the
    // pop, while the media flies off on its own, and stops it closing twice.
    var dismissing by remember { mutableStateOf(false) }
    // The buttons and video controls are there from the start and go once the viewer leaves.
    val leaving = flight.isLeaving
    fun close(event: MediaViewerEvent) {
        if (dismissing) return
        dismissing = true
        flight.close { state.eventSink(event) }
    }
    fun dismiss() = close(MediaViewerEvent.Dismiss)
    fun openComments() {
        // The post's page shows the album's cover, so that's where the picture goes: it changes keys a frame before it leaves.
        if (sharedKey != null && sharedKey != state.sharedKey && !dismissing) toCover = true else close(MediaViewerEvent.OpenComments)
    }
    LaunchedEffect(toCover) {
        if (!toCover) return@LaunchedEffect
        withFrameNanos {}
        close(MediaViewerEvent.OpenComments)
    }
    KeyCommandHandler { command ->
        val target = when (command) {
            KeyCommand.Forward, KeyCommand.NextItem -> pager.currentPage + 1
            KeyCommand.Back, KeyCommand.PreviousItem -> pager.currentPage - 1
            KeyCommand.Open -> return@KeyCommandHandler state.hasComments.also { if (it) openComments() }
            else -> return@KeyCommandHandler false
        }
        (target in 0 until pager.pageCount).also { if (it) scope.launch { pager.animateScrollToPage(target, animationSpec = pageSpec) } }
    }
    val progress = (abs(dismissOffset.value) / (heightPx * 0.5f)).coerceIn(0f, 1f)
    SideEffect { drag.fraction = progress * DRAG_HOMEWARD }
    // With no thumbnail to go to, a flick past the threshold keeps the media moving off screen with the finger's velocity while the
    // backdrop fades out, then the viewer closes. Releasing short of it springs back.
    var exitFrom by remember { mutableStateOf<Float?>(null) }
    val exitFade = exitFrom?.let { from ->
        ((abs(dismissOffset.value) - abs(from)) / (heightPx - abs(from)).coerceAtLeast(1f)).coerceIn(0f, 1f)
    } ?: 0f
    // Light bar icons over the black backdrop; once a drag or a back swipe has faded it past halfway, or the viewer is on
    // its way out, the screen underneath shows through and its theme takes the bars back.
    if (exitFrom == null && progress < 0.5f && flight.isOverlayShowing) SystemBarIcons(onDarkBackground = true)
    val settle = OrbitMotion.defaultSpatial<Float>()
    val flyOut = OrbitMotion.fastSpatial<Float>()
    fun dismissWithFling(velocity: Float) {
        // From a thumbnail, the media flies back into it from wherever the drag left it.
        if (sharedKey != null) {
            dismiss()
            return
        }
        val direction = when {
            abs(velocity) > DISMISS_VELOCITY / 4 -> sign(velocity)
            dismissOffset.value != 0f -> sign(dismissOffset.value)
            else -> 1f
        }
        exitFrom = dismissOffset.value
        dismissing = true
        scope.launch {
            // Bounded at the screen edge, so the spring ends the moment the media has left the screen.
            dismissOffset.updateBounds(-heightPx, heightPx)
            dismissOffset.animateTo(direction * heightPx, flyOut, initialVelocity = velocity)
            // Back may have closed it on the way.
            flight.close { state.eventSink(MediaViewerEvent.Dismiss) }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .then(activity.watch)
            .onGloballyPositioned {
                heightPx = it.size.height.toFloat()
                middle = it.size.center.toOffset()
            }
            // Volume up unmutes the current video; the key still reaches the system to change the volume.
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.VolumeUp) unmuteRequests++
                false
            }
            .focusRequester(focus)
            .focusable()
            .drawBehind { drawRect(Color.Black, alpha = (1f - progress * 0.85f) * (1f - exitFade)) }
            .draggable(
                orientation = Orientation.Vertical,
                enabled = !zoomed && !dismissing,
                state = rememberDraggableState { delta -> scope.launch { dismissOffset.snapTo(dismissOffset.value + delta) } },
                onDragStarted = { start -> if (dismissOffset.value == 0f) drag.grab = start - middle },
                onDragStopped = { velocity ->
                    if (dismissing) return@draggable
                    val flicked = abs(dismissOffset.value) > heightPx * DISMISS_FRACTION || abs(velocity) > DISMISS_VELOCITY
                    if (flicked) {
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
        if (state.items.isEmpty()) {
            HostedPlaceholder(state, pageModifier.graphicsLayer { alpha = if (flying) 0f else 1f })
        }
        if (sharedKey != null) {
            FlightImage(
                key = sharedKey,
                item = state.items.getOrNull(pager.currentPage),
                hosted = state.hosted,
                visible = flying,
                drag = drag,
                isOneOfSeveral = state.items.size > 1,
                modifier = pageModifier,
            )
        }
        // Pages wait for the media settings (a frame or two), so a video never starts with the wrong mute state.
        if (playback != null) {
            HorizontalPager(
                state = pager,
                userScrollEnabled = !zoomed,
                beyondViewportPageCount = 1,
                modifier = pageModifier,
            ) { page ->
                val pageZoom = remember { PageZoom() }
                val isCurrent = page == pager.currentPage
                SideEffect { if (isCurrent) zoom = pageZoom }
                MediaPage(
                    zoom = pageZoom,
                    item = state.items[page],
                    active = isCurrent,
                    controlsVisible = chromeVisible && progress < 0.2f && !leaving,
                    speed = speed,
                    playback = playback,
                    onSpeedChange = { speed = it },
                    onMuteChosen = { state.eventSink(MediaViewerEvent.MuteChosen(it)) },
                    onZoomChanged = { if (page == pager.currentPage) zoomed = it },
                    unmuteRequests = unmuteRequests,
                    onSave = { state.eventSink(MediaViewerEvent.Save(listOf(state.items[page]))) },
                    onShare = { shareLink(state.items[page]) },
                    onScrubbingChanged = { scrubbing = it },
                    onWatchingChanged = { watching = it },
                    controlsExit = controlsExit,
                    bottomInset = controlsInset,
                    // The pages beside it slide by as usual.
                    flying = flying && isCurrent,
                    leaving = leaving,
                    onTap = {
                        timedOut = false
                        chromeVisible = !chromeVisible
                    },
                )
            }
        }
        // Tap toggles the chrome the same way it toggles the video controls: a fast fade, with the top bar
        // also sliding a few dp so it reads as tucking away rather than blinking out. On the way in it fades with the
        // backdrop, on the same spec.
        AnimatedVisibility(
            visible = chromeVisible && !scrubbing && progress < 0.2f && !leaving,
            enter = fadeIn(if (phase == FlightPhase.Open) OrbitMotion.fastEffects() else OrbitMotion.defaultEffects()),
            exit = fadeOut(controlsExit),
            modifier = Modifier.drawAboveFlights().fillMaxSize(),
        ) {
            val slide = OrbitMotion.fastSpatial<IntOffset>()
            val nudge = with(LocalDensity.current) { CHROME_NUDGE.roundToPx() }
            Box(Modifier.fillMaxSize()) {
                ViewerChrome(
                    topBarModifier = Modifier.animateEnterExit(
                        enter = slideInVertically(slide) { -nudge },
                        exit = slideOutVertically(slide) { -nudge },
                    ),
                    count = state.items.size,
                    item = state.items.getOrNull(pager.currentPage),
                    linkedPost = state.linkedPost,
                    capabilities = state.capabilities,
                    onLinkedPostEvent = state.eventSink,
                    isSaving = state.isSaving,
                    onClose = ::dismiss,
                    onComments = ::openComments,
                    onSave = { state.items.getOrNull(pager.currentPage)?.let { state.eventSink(MediaViewerEvent.Save(listOf(it))) } },
                    onSaveAll = { state.eventSink(MediaViewerEvent.Save(state.items)) },
                    onChoosingSave = { choosingSave = it },
                    onBottomHeightChanged = { chromeBottomPx = it },
                )
            }
        }
        // An album says which of its items is on screen along with the controls, and also while it's being paged through
        // with them hidden.
        AnimatedVisibility(
            visible = state.items.size > 1 && (chromeVisible || paging) && !scrubbing && progress < 0.2f && !leaving,
            enter = fadeIn(OrbitMotion.fastEffects()),
            exit = fadeOut(controlsExit),
            modifier = Modifier.align(Alignment.TopCenter).drawAboveFlights(),
            content = { PageCount(pager.currentPage, state.items.size) },
        )
        // Apollo's "Saved!" banner, above the video controls and whatever is under them.
        OrbitSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = SNACKBAR_RISE + controlsInset))
    }
}

/** How long an album's "2 / 5" stays after a swipe with the controls hidden. */
private const val PAGE_COUNT_MS = 1_500L

private const val DISMISS_FRACTION = 0.18f
private const val DISMISS_VELOCITY = 2_500f

/** How far toward its thumbnail's size a drag takes the media at most, so there's always some of it past the finger. */
private const val DRAG_HOMEWARD = 0.6f

/** Clears a video's controls. */
private val SNACKBAR_RISE = 96.dp

/** How far the top bar slides as the chrome hides or shows (MOTION_AUDIT M19). */
private val CHROME_NUDGE = 8.dp
