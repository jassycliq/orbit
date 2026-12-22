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
import androidx.compose.runtime.derivedStateOf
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
import com.jassycliq.orbit.core.designsystem.components.isScreenLeaving
import com.jassycliq.orbit.core.designsystem.components.isScreenSettled
import com.jassycliq.orbit.core.designsystem.components.OrbitSnackbarHost
import com.jassycliq.orbit.core.designsystem.components.isScreenTransitionRunning
import com.jassycliq.orbit.core.designsystem.components.rememberFlightDrag
import com.jassycliq.orbit.core.designsystem.components.rememberShareText
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.toast_link_copied
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.designsystem.theme.SystemBarIcons
import com.jassycliq.orbit.core.media.AllowRotation
import com.jassycliq.orbit.core.media.shareableMediaUrl
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.keyboard.KeyCommandHandler
import com.jassycliq.orbit.core.navigation.PostMediaKey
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
 * Apollo-style media viewer: swipe sideways through albums, pinch or double-tap to zoom, and flick down to
 * dismiss (the backdrop fades with the drag; a short flick springs back). A flick up opens the post's
 * comments in a sheet over the still-playing media; it dismisses too when there's no post, or when it starts
 * before the viewer has finished opening. Videos and GIFs play inline, picking up where the feed left them. A flick
 * carries the media off screen before the viewer closes.
 */
@CircuitInject(MediaViewerScreen::class, AppScope::class)
@Composable
fun MediaViewerUi(state: MediaViewerState, modifier: Modifier = Modifier) {
    val pager = rememberPagerState(initialPage = state.startIndex.coerceIn(0, (state.items.size - 1).coerceAtLeast(0))) { state.items.size }
    val dismissOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var heightPx by remember { mutableStateOf(1f) }
    var middle by remember { mutableStateOf(Offset.Zero) }
    // Smart Rotation Lock keeps the app in portrait, but media follows the device into landscape.
    AllowRotation()
    // Apollo's opening: the media flies out of the tapped thumbnail (a shared element) while the backdrop
    // fades in, and flies back into it on close. While it flies, it stands in for the pager's media.
    val sharedKey = state.sharedPostId?.let { PostMediaKey(it) }
    // A drag starts the same flight: the media shrinks toward its thumbnail under the finger, and goes on from there.
    val drag = rememberFlightDrag(sharedKey)
    val dragging by remember(drag) { derivedStateOf { drag.isUnderWay } }
    val flying = sharedKey != null && (isScreenTransitionRunning || dragging)
    var zoomed by remember { mutableStateOf(false) }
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
    // Apollo-Reborn's upward flick: the post's comments in a sheet over the media.
    var commentsOpen by rememberSaveable { mutableStateOf(false) }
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
    // Hardware keyboard: ←/→ (and ↓/↑) page through an album; back on the first page closes, as does Escape.
    // Return opens the comments.
    val pageSpec = OrbitMotion.defaultSpatial<Float>()
    // The viewer keeps taking input while its media flies in or out. Until it has settled, a flick up dismisses
    // like a flick down; comments never open over a viewer that's still moving.
    // `dismissing` also covers the stretch before the pop, while the media flies off on its own, and stops a
    // second Dismiss.
    var dismissing by remember { mutableStateOf(false) }
    val settled = isScreenSettled
    // The buttons and video controls are there from the start and go once the viewer leaves.
    val leaving = isScreenLeaving
    val canOpenComments = state.commentsPostId != null && settled && !dismissing
    // What a flick up does is fixed when the drag starts, so it can't change under the finger as the viewer settles.
    var upOpensComments by remember { mutableStateOf(false) }
    fun dismiss() {
        if (dismissing) return
        dismissing = true
        state.eventSink(MediaViewerEvent.Dismiss)
    }
    KeyCommandHandler { command ->
        val target = when (command) {
            KeyCommand.Forward, KeyCommand.NextItem -> pager.currentPage + 1
            KeyCommand.Back, KeyCommand.PreviousItem -> pager.currentPage - 1
            KeyCommand.Open -> return@KeyCommandHandler canOpenComments.also { if (it) commentsOpen = true }
            else -> return@KeyCommandHandler false
        }
        (target in 0 until pager.pageCount).also { if (it) scope.launch { pager.animateScrollToPage(target, animationSpec = pageSpec) } }
    }
    val progress = (abs(dismissOffset.value) / (heightPx * 0.5f)).coerceIn(0f, 1f)
    // Up toward the comments the media only moves: it isn't leaving.
    SideEffect { drag.fraction = if (upOpensComments && dismissOffset.value < 0f) 0f else progress * DRAG_HOMEWARD }
    // With no thumbnail to go to, a flick past the threshold keeps the media moving off screen with the finger's velocity while the
    // backdrop fades out, then the viewer closes. Releasing short of it springs back.
    var exitFrom by remember { mutableStateOf<Float?>(null) }
    val exitFade = exitFrom?.let { from ->
        ((abs(dismissOffset.value) - abs(from)) / (heightPx - abs(from)).coerceAtLeast(1f)).coerceIn(0f, 1f)
    } ?: 0f
    // Light bar icons over the black backdrop; once a drag has faded it past halfway, or the viewer is on its
    // way out, the screen underneath shows through and its theme takes the bars back.
    if (exitFrom == null && progress < 0.5f) SystemBarIcons(onDarkBackground = true)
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
            state.eventSink(MediaViewerEvent.Dismiss)
        }
    }

    Box(
        modifier
            .fillMaxSize()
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
                onDragStarted = { start ->
                    upOpensComments = canOpenComments
                    if (dismissOffset.value == 0f) drag.grab = start - middle
                },
                onDragStopped = { velocity ->
                    if (dismissing) return@draggable
                    val flicked = abs(dismissOffset.value) > heightPx * DISMISS_FRACTION || abs(velocity) > DISMISS_VELOCITY
                    val upward = velocity < 0f || (velocity == 0f && dismissOffset.value < 0f)
                    if (flicked && upward && upOpensComments) {
                        commentsOpen = true
                        scope.launch { dismissOffset.animateTo(0f, settle, initialVelocity = velocity) }
                    } else if (flicked) {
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
                MediaPage(
                    item = state.items[page],
                    active = page == pager.currentPage,
                    controlsVisible = chromeVisible && progress < 0.2f && !leaving,
                    speed = speed,
                    playback = playback,
                    onSpeedChange = { speed = it },
                    onMuteChosen = { state.eventSink(MediaViewerEvent.MuteChosen(it)) },
                    onZoomChanged = { if (page == pager.currentPage) zoomed = it },
                    unmuteRequests = unmuteRequests,
                    onSave = { state.eventSink(MediaViewerEvent.Save(listOf(state.items[page]))) },
                    onShare = { shareLink(state.items[page]) },
                    flying = flying,
                    leaving = leaving,
                    onTap = { chromeVisible = !chromeVisible },
                )
            }
        }
        // Tap toggles the chrome the same way it toggles the video controls: a fast fade, with the top bar
        // also sliding a few dp so it reads as tucking away rather than blinking out. On the way in it fades with the
        // backdrop, on the same spec.
        AnimatedVisibility(
            visible = chromeVisible && progress < 0.2f && !leaving,
            enter = fadeIn(if (settled) OrbitMotion.fastEffects() else OrbitMotion.defaultEffects()),
            exit = fadeOut(OrbitMotion.fastEffects()),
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
                    current = pager.currentPage,
                    count = state.items.size,
                    item = state.items.getOrNull(pager.currentPage),
                    hasComments = state.hasComments,
                    linkedPost = state.linkedPost,
                    capabilities = state.capabilities,
                    onLinkedPostEvent = state.eventSink,
                    isSaving = state.isSaving,
                    onClose = ::dismiss,
                    onComments = { state.eventSink(MediaViewerEvent.OpenComments) },
                    onSave = { state.items.getOrNull(pager.currentPage)?.let { state.eventSink(MediaViewerEvent.Save(listOf(it))) } },
                    onSaveAll = { state.eventSink(MediaViewerEvent.Save(state.items)) },
                    onShare = { state.items.getOrNull(pager.currentPage)?.let(::shareLink) },
                )
            }
        }
        if (commentsOpen) {
            state.commentsPostId?.let { postId ->
                CommentsSheet(
                    postId = postId,
                    onGoTo = { state.eventSink(MediaViewerEvent.GoTo(it)) },
                    onDismiss = { commentsOpen = false },
                )
            }
        }
        // Apollo's "Saved!" banner, above the video controls and the Comments button.
        OrbitSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 128.dp))
    }
}

private const val DISMISS_FRACTION = 0.18f

/** How far toward its thumbnail's size a drag takes the media at most, so there's always some of it past the finger. */
private const val DRAG_HOMEWARD = 0.6f
private const val DISMISS_VELOCITY = 2_500f

/** How far the top bar slides as the chrome hides or shows (MOTION_AUDIT M19). */
private val CHROME_NUDGE = 8.dp
