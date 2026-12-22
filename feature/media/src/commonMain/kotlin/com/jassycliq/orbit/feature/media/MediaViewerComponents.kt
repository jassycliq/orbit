package com.jassycliq.orbit.feature.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.jassycliq.orbit.core.designsystem.components.animate
import com.jassycliq.orbit.core.designsystem.components.drawAboveFlights
import coil3.compose.rememberAsyncImagePainter
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.OrbitButton
import com.jassycliq.orbit.core.designsystem.components.OrbitFilledTonalButton
import com.jassycliq.orbit.core.designsystem.components.OrbitFilledTonalIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingIndicator
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingSize
import com.jassycliq.orbit.core.designsystem.components.OrbitOutlinedButton
import com.jassycliq.orbit.core.designsystem.components.OrbitSlider
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.SheetAction
import com.jassycliq.orbit.core.designsystem.components.FlightDrag
import com.jassycliq.orbit.core.designsystem.components.orbitDraggedElement
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_close
import com.jassycliq.orbit.core.designsystem.resources.action_more
import com.jassycliq.orbit.core.designsystem.resources.action_open_in_browser
import com.jassycliq.orbit.core.designsystem.resources.action_share_link
import com.jassycliq.orbit.core.designsystem.resources.comments
import com.jassycliq.orbit.core.designsystem.resources.mute
import com.jassycliq.orbit.core.designsystem.resources.unmute
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.media.MediaIcons
import com.jassycliq.orbit.core.media.HOLD_SPEED
import com.jassycliq.orbit.core.media.PlaybackSpeeds
import com.jassycliq.orbit.core.media.isFastHoldZone
import com.jassycliq.orbit.core.media.SharedVideo
import com.jassycliq.orbit.core.media.HoldVideoStill
import com.jassycliq.orbit.core.media.MediaLoadingIndicator
import com.jassycliq.orbit.core.media.VideoPlayer
import com.jassycliq.orbit.core.media.videoFlightSource
import com.jassycliq.orbit.core.media.videoInFlight
import com.jassycliq.orbit.core.media.videoStill
import com.jassycliq.orbit.core.media.VideoSource
import com.jassycliq.orbit.core.media.VideoSurface
import com.jassycliq.orbit.core.media.formatPlaybackTime
import com.jassycliq.orbit.core.media.hostOf
import com.jassycliq.orbit.core.media.inlineVideoSupported
import com.jassycliq.orbit.core.media.rememberSharedVideoPlayer
import com.jassycliq.orbit.core.media.scrubTarget
import com.jassycliq.orbit.core.media.speedLabel
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.MediaStill
import com.jassycliq.orbit.core.model.ZoomLimits
import com.jassycliq.orbit.data.media.MediaError
import com.jassycliq.orbit.data.media.MediaFailure
import com.jassycliq.orbit.feature.media.resources.Res
import com.jassycliq.orbit.feature.media.resources.host_imgur
import com.jassycliq.orbit.feature.media.resources.host_redgifs
import com.jassycliq.orbit.feature.media.resources.host_streamable
import com.jassycliq.orbit.feature.media.resources.hosted_album_failed_title
import com.jassycliq.orbit.feature.media.resources.hosted_error_empty
import com.jassycliq.orbit.feature.media.resources.hosted_error_failed
import com.jassycliq.orbit.feature.media.resources.hosted_error_failed_status
import com.jassycliq.orbit.feature.media.resources.hosted_error_key_rejected
import com.jassycliq.orbit.feature.media.resources.hosted_error_missing_imgur_key
import com.jassycliq.orbit.feature.media.resources.hosted_error_rate_limited
import com.jassycliq.orbit.feature.media.resources.hosted_error_removed
import com.jassycliq.orbit.feature.media.resources.hosted_error_still_processing
import com.jassycliq.orbit.feature.media.resources.hosted_error_unreachable
import com.jassycliq.orbit.feature.media.resources.hosted_open_in_browser
import com.jassycliq.orbit.feature.media.resources.hosted_try_again
import com.jassycliq.orbit.feature.media.resources.hosted_video_failed_title
import com.jassycliq.orbit.feature.media.resources.media_hold_speed
import com.jassycliq.orbit.feature.media.resources.media_host_error
import com.jassycliq.orbit.feature.media.resources.media_page_position
import com.jassycliq.orbit.feature.media.resources.media_pause
import com.jassycliq.orbit.feature.media.resources.media_play
import com.jassycliq.orbit.feature.media.resources.media_play_video
import com.jassycliq.orbit.feature.media.resources.media_playback_position
import com.jassycliq.orbit.feature.media.resources.media_playback_speed
import com.jassycliq.orbit.feature.media.resources.media_save_all
import com.jassycliq.orbit.feature.media.resources.media_speed_normal
import com.jassycliq.orbit.feature.media.resources.media_tap_to_open
import com.jassycliq.orbit.feature.media.screen.HostedSource
import com.jassycliq.orbit.feature.media.screen.MediaItem
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.Star
import com.jassycliq.orbit.core.designsystem.components.OrbitBottomSheet
import com.jassycliq.orbit.core.designsystem.components.OrbitTextButton
import com.jassycliq.orbit.core.designsystem.resources.comment_count
import com.jassycliq.orbit.core.model.compactCount
import org.jetbrains.compose.resources.pluralStringResource
import com.jassycliq.orbit.core.designsystem.components.ShareSheet
import com.jassycliq.orbit.core.designsystem.components.VoteControls
import com.jassycliq.orbit.core.designsystem.components.shareContent
import com.jassycliq.orbit.core.designsystem.resources.action_save
import com.jassycliq.orbit.core.designsystem.resources.action_share
import com.jassycliq.orbit.core.designsystem.resources.action_unsave
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.foundation.CircuitContent
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.screen.Screen
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * One page: a zoomable image, or a video. Pinch zooms; while zoomed, one-finger drags pan (and the pager +
 * dismiss gesture are disabled by the host). Double-tap zooms to 2.5x around the tapped spot, or back to 1x, animated. Videos zoom like images, play
 * while their page is [active], and scrub with a horizontal press-drag anywhere on the frame. Long-press
 * opens Apollo's media menu: Save/Download, Share link, the playback speed choices (videos) and Open in
 * browser, except on a video's right third, where holding plays it at 2× until you let go. Each bump of
 * [unmuteRequests] (a volume-up key press) unmutes the active video. [playback] decides whether videos start
 * muted and whether ones with sound loop; [onMuteChosen] reports a mute choice so the viewer can remember it.
 * While the viewer is [flying] open or home, the media that flies stands in for this page's (a video plays on in
 * it); only the controls show here, until the viewer is [leaving].
 */
@Composable
fun MediaPage(
    item: MediaItem,
    active: Boolean,
    controlsVisible: Boolean,
    speed: Float,
    playback: ViewerPlayback,
    onSpeedChange: (Float) -> Unit,
    onMuteChosen: (Boolean) -> Unit,
    onZoomChanged: (Boolean) -> Unit,
    unmuteRequests: Int,
    onSave: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    flying: Boolean = false,
    leaving: Boolean = false,
    onTap: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()
    val zoomSpec = OrbitMotion.defaultSpatial<Float>()
    var zoomAnimation by remember { mutableStateOf<Job?>(null) }
    // A pinch past the limits meets friction instead of a wall ([ZoomLimits]); see settleZoom.
    fun pinchTo(rawScale: Float) {
        zoomAnimation?.cancel()
        scale = ZOOM_LIMITS.resist(rawScale)
        if (scale <= 1f) offset = Offset.Zero
        onZoomChanged(scale > 1f)
    }
    // Double-tap zoom: scale and pan move together on one spring, so the spot you tapped stays under your
    // finger on the way in, and the media glides back to fit on the way out.
    fun animateZoom(targetScale: Float, targetOffset: Offset) {
        zoomAnimation?.cancel()
        val fromScale = scale
        val fromOffset = offset
        onZoomChanged(targetScale > 1f)
        zoomAnimation = scope.launch {
            animate(0f, 1f, animationSpec = zoomSpec) { fraction, _ ->
                scale = fromScale + (targetScale - fromScale) * fraction
                offset = lerp(fromOffset, targetOffset, fraction)
            }
            scale = targetScale
            offset = targetOffset
        }
    }
    // Fingers up past a limit: spring back to it. Zooming back in from 5.5x keeps the same spot centered.
    fun settleZoom() {
        val target = ZOOM_LIMITS.settle(scale) ?: return
        animateZoom(target, if (target <= 1f) Offset.Zero else offset * (target / scale))
    }
    val uriHandler = LocalUriHandler.current
    val video = if (item.isVideo && inlineVideoSupported) rememberViewerPlayer(item, active, speed, playback) else null
    val player = video?.player
    var menuOpen by remember { mutableStateOf(false) }
    // Apollo-Reborn's hold for 2×: only while the finger stays down on the video's right third.
    var holdingFast by remember { mutableStateOf(false) }
    val currentSpeed by rememberUpdatedState(speed)
    val haptics = LocalHapticFeedback.current
    // Apollo: the volume buttons unmute a fullscreen video (and that choice is remembered for the viewer).
    LaunchedEffect(unmuteRequests) {
        if (unmuteRequests > 0 && active && player != null && !item.isGif && player.isMuted) {
            player.updateMuted(false)
            onMuteChosen(false)
        }
    }

    Box(
        modifier
            .fillMaxSize()
            // Declared before the zoom handler so a zoomed pan (which that handler consumes) never scrubs.
            .then(if (player != null) Modifier.scrubGesture(player, isZoomed = { scale > 1f }) else Modifier)
            .pointerInput(item.url, player) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { tap ->
                        if (scale > 1f) {
                            animateZoom(1f, Offset.Zero)
                        } else {
                            // graphicsLayer scales about the center, so shift by how far the tap is from it.
                            val center = Offset(size.width / 2f, size.height / 2f)
                            animateZoom(DOUBLE_TAP_SCALE, (tap - center) * (1f - DOUBLE_TAP_SCALE))
                        }
                    },
                    onLongPress = { press ->
                        if (player != null && isFastHoldZone(press.x, size.width.toFloat())) {
                            holdingFast = true
                            player.updateSpeed(HOLD_SPEED)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else {
                            menuOpen = true
                        }
                    },
                    onPress = {
                        tryAwaitRelease()
                        if (holdingFast) {
                            holdingFast = false
                            player?.updateSpeed(currentSpeed)
                        }
                    },
                )
            }
            .pointerInput(item.url) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    // The fingers' own scale; the shown scale is this with friction past the limits.
                    var rawScale = scale
                    var pinched = false
                    do {
                        val event = awaitPointerEvent()
                        val pointers = event.changes.count { it.pressed }
                        if (pointers >= 2 || scale > 1f) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (zoom != 1f) {
                                rawScale *= zoom
                                pinched = true
                                pinchTo(rawScale)
                            }
                            if (scale > 1f && pan != Offset.Zero) {
                                zoomAnimation?.cancel()
                                offset += pan
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    if (pinched) settleZoom()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val contentModifier = Modifier.fillMaxSize().graphicsLayer {
            alpha = if (flying) 0f else 1f
            scaleX = scale
            scaleY = scale
            translationX = offset.x
            translationY = offset.y
        }
        when {
            video != null && player != null -> {
                VideoSurface(
                    video = video,
                    modifier = contentModifier.videoFlightSource(video, flying),
                    contentScale = ContentScale.Fit,
                    shutter = {
                        RemoteImage(
                            item.posterUrl,
                            null,
                            Modifier.fillMaxSize().background(Color.Black),
                            contentScale = ContentScale.Fit,
                            // No poster: a frame from the video stands in until it plays.
                            still = MediaStill.VideoFrame(item.url),
                        )
                        // Where the feed or post page was in the video, until it draws here.
                        Box(Modifier.fillMaxSize().videoStill(item.videoSource(), ContentScale.Fit))
                    },
                )
                when {
                    flying -> Unit
                    player.error != null -> MediaErrorCard(item.url) { uriHandler.openUri(item.url) }
                    else -> MediaLoadingIndicator(player.isBuffering && !video.isDrawing)
                }
                // The 2× badge shows while the right third is held.
                AnimatedVisibility(
                    visible = holdingFast,
                    enter = fadeIn(OrbitMotion.fastEffects()),
                    exit = fadeOut(OrbitMotion.fastEffects()),
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = HOLD_BADGE_TOP),
                ) {
                    Surface(shape = MaterialTheme.shapes.extraLarge, color = Color.Black.copy(alpha = 0.7f), contentColor = Color.White) {
                        Text(
                            stringResource(Res.string.media_hold_speed, speedLabel(HOLD_SPEED)),
                            Modifier.padding(horizontal = Dimens.space16, vertical = Dimens.space8),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                // The scrub time fades in as a scrub starts (press-drag or seek bar) and out once it ends.
                AnimatedVisibility(
                    visible = player.isScrubbing,
                    enter = fadeIn(OrbitMotion.fastEffects()),
                    exit = fadeOut(OrbitMotion.fastEffects()),
                ) {
                    Surface(shape = MaterialTheme.shapes.extraLarge, color = Color.Black.copy(alpha = 0.7f), contentColor = Color.White) {
                        Text(
                            stringResource(Res.string.media_playback_position, formatPlaybackTime(player.positionMs), formatPlaybackTime(player.durationMs)),
                            Modifier.padding(horizontal = Dimens.space16, vertical = Dimens.space8),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = controlsVisible && player.error == null,
                    enter = fadeIn(OrbitMotion.defaultEffects()),
                    exit = fadeOut(OrbitMotion.fastEffects()),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .drawAboveFlights()
                        .navigationBarsPadding()
                        .padding(start = Dimens.space16, end = Dimens.space16, bottom = CONTROLS_BOTTOM_INSET),
                ) {
                    VideoControls(
                        player = player,
                        hasAudio = !item.isGif,
                        onToggleMute = {
                            player.updateMuted(!player.isMuted)
                            onMuteChosen(player.isMuted)
                        },
                    )
                }
            }
            item.isVideo -> {
                RemoteImage(item.posterUrl, null, contentModifier, contentScale = ContentScale.Fit)
                // No inline player on this platform (desktop): hand the stream to the system.
                AnimatedVisibility(
                    visible = !leaving,
                    enter = fadeIn(OrbitMotion.fastEffects()),
                    exit = fadeOut(OrbitMotion.fastEffects()),
                    modifier = Modifier.drawAboveFlights(),
                ) {
                    OrbitFilledTonalButton(onClick = { uriHandler.openUri(item.url) }) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Text(stringResource(Res.string.media_play_video))
                    }
                }
            }
            else -> ViewerImage(item, contentModifier)
        }
        Box(Modifier.align(Alignment.Center)) {
            MediaMenu(
                expanded = menuOpen,
                item = item,
                speed = speed.takeIf { player != null },
                onSpeedChange = onSpeedChange,
                onSave = onSave,
                onShare = onShare,
                onOpenInBrowser = { uriHandler.openUri(item.url) },
                onDismiss = { menuOpen = false },
            )
        }
    }
}

/**
 * The viewer's player for [item]: the same player as the feed row or post header it opened from (so the
 * video carries on without rebuffering), owned by the viewer while it's open. It plays only while its page is
 * current, at the viewer-wide [speed], and starts muted or not per Unmute Videos When Opened (GIFs have no
 * audio, so they stay muted and never take audio focus). GIFs always loop; videos with sound loop when Loop
 * Videos with Audio is on.
 */
@Composable
private fun rememberViewerPlayer(item: MediaItem, active: Boolean, speed: Float, playback: ViewerPlayback): SharedVideo {
    val source = remember(item) { item.videoSource() }
    return rememberSharedVideoPlayer(
        source = source,
        active = active,
        loop = item.isGif || playback.loopWithAudio,
        muted = item.isGif || playback.startMuted,
        speed = speed,
    )
}

private fun MediaItem.videoSource() = VideoSource(url, hlsUrl, isGif)

/**
 * Apollo's press-drag scrub: a horizontal drag anywhere on the video; the full width spans the video. The
 * picture follows the finger frame by frame (the player's scrubbing mode), then playback carries on.
 */
private fun Modifier.scrubGesture(player: VideoPlayer, isZoomed: () -> Boolean): Modifier =
    pointerInput(player) {
        var startMs = 0L
        var dragPx = 0f
        try {
            detectHorizontalDragGestures(
                onDragStart = {
                    startMs = player.positionMs
                    dragPx = 0f
                },
                onDragEnd = { player.stopScrubbing() },
                onDragCancel = { player.stopScrubbing() },
                onHorizontalDrag = { change, amount ->
                    if (!isZoomed()) {
                        change.consume()
                        dragPx += amount
                        player.scrubTo(scrubTarget(startMs, dragPx, size.width.toFloat(), player.durationMs))
                    }
                },
            )
        } finally {
            // The page left mid-drag: never leave the shared player held in scrubbing mode.
            player.stopScrubbing()
        }
    }

@Composable
private fun VideoControls(player: VideoPlayer, hasAudio: Boolean, onToggleMute: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Black.copy(alpha = 0.6f),
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth().widthIn(max = 640.dp),
    ) {
        Row(Modifier.padding(horizontal = Dimens.space4), verticalAlignment = Alignment.CenterVertically) {
            OrbitIconButton(
                onClick = { player.togglePlay() },
                content = { Icon(if (player.isPlaying) MediaIcons.Pause else Icons.Filled.PlayArrow, stringResource(if (player.isPlaying) Res.string.media_pause else Res.string.media_play)) },
            )
            Text(formatPlaybackTime(player.positionMs), style = MaterialTheme.typography.labelMedium)
            OrbitSlider(
                value = player.progress,
                onValueChange = { player.scrubTo((it * player.durationMs).toLong()) },
                onValueChangeFinished = player::stopScrubbing,
                modifier = Modifier.weight(1f).padding(horizontal = Dimens.space8),
            )
            Text(formatPlaybackTime(player.durationMs), style = MaterialTheme.typography.labelMedium)
            if (hasAudio) {
                OrbitIconButton(
                    onClick = onToggleMute,
                    content = { Icon(if (player.isMuted) MediaIcons.VolumeOff else MediaIcons.VolumeUp, stringResource(if (player.isMuted) DsRes.string.unmute else DsRes.string.mute)) },
                )
            } else {
                Spacer(Modifier.size(Dimens.space12))
            }
        }
    }
}

/**
 * Apollo's long-press media menu: Save Image / Save GIF / Download Video, Share Link, the Playback Speed
 * choices with the current one checked (videos with a player, so [speed] is non-null), and Open in browser.
 */
@Composable
private fun MediaMenu(
    expanded: Boolean,
    item: MediaItem,
    speed: Float?,
    onSpeedChange: (Float) -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!expanded) return
    ActionSheet(
        onDismiss = onDismiss,
        actions = buildList {
            add(SheetAction(saveLabel(item), Icons.Filled.Done, onClick = onSave))
            add(SheetAction(stringResource(DsRes.string.action_share_link), Icons.Filled.Share, onClick = onShare))
            speed?.let { current ->
                PlaybackSpeeds.forEach { option ->
                    add(
                        SheetAction(
                            label = if (option == 1f) stringResource(Res.string.media_speed_normal) else speedLabel(option),
                            icon = Icons.Filled.PlayArrow,
                            supportingText = if (option == PlaybackSpeeds.first()) stringResource(Res.string.media_playback_speed) else null,
                            selected = option == current,
                        ) { onSpeedChange(option) },
                    )
                }
            }
            add(SheetAction(stringResource(DsRes.string.action_open_in_browser), Icons.AutoMirrored.Filled.ExitToApp, onClick = onOpenInBrowser))
        },
    )
}

/** Apollo's failed-media card: "<host> error :(" / "Tap to open in browser". */
@Composable
private fun MediaErrorCard(url: String, onOpen: () -> Unit) {
    Surface(onClick = onOpen, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(Dimens.space16), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.media_host_error, hostOf(url)), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(Res.string.media_tap_to_open), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Keeps the video controls above the chrome's caption/Comments row. */
private val CONTROLS_BOTTOM_INSET = 72.dp

/** The 2× badge sits below the top bar's buttons. */
private val HOLD_BADGE_TOP = 72.dp

@Composable
fun BoxScope.ViewerChrome(
    current: Int,
    count: Int,
    item: MediaItem?,
    hasComments: Boolean,
    isSaving: Boolean,
    linkedPost: Post? = null,
    capabilities: SourceCapabilities = SourceCapabilities.All,
    onLinkedPostEvent: (MediaViewerEvent) -> Unit = {},
    onClose: () -> Unit,
    onComments: () -> Unit,
    onSave: () -> Unit,
    onSaveAll: () -> Unit,
    onShare: () -> Unit,
    topBarModifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        topBarModifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(Dimens.space8),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OrbitFilledTonalIconButton(onClick = onClose, content = { Icon(Icons.Filled.Close, stringResource(DsRes.string.action_close)) })
        if (count > 1) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = Color.Black.copy(alpha = 0.6f),
                content = { Text(stringResource(Res.string.media_page_position, current + 1, count), Modifier.padding(horizontal = Dimens.space12, vertical = Dimens.space4), color = Color.White) },
            )
        }
        Box {
            OrbitFilledTonalIconButton(
                onClick = { menuOpen = true },
                content = { if (isSaving) OrbitLoadingIndicator(size = OrbitLoadingSize.Icon) else Icon(Icons.Filled.MoreVert, stringResource(DsRes.string.action_more)) },
            )
            if (menuOpen && item != null) {
                ActionSheet(
                    onDismiss = { menuOpen = false },
                    actions = buildList {
                        // Save rows leave while a save runs, so it can't start twice.
                        if (!isSaving) {
                            add(SheetAction(saveLabel(item), Icons.Filled.Done, onClick = onSave))
                            // Apollo's Save All Media for galleries.
                            if (count > 1) add(SheetAction(stringResource(Res.string.media_save_all, count), Icons.Filled.Done, onClick = onSaveAll))
                        }
                        add(SheetAction(stringResource(DsRes.string.action_share_link), Icons.Filled.Share, onClick = onShare))
                        add(SheetAction(stringResource(DsRes.string.action_open_in_browser), Icons.AutoMirrored.Filled.ExitToApp) { uriHandler.openUri(item.url) })
                    },
                )
            }
        }
    }
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(Dimens.space16),
        verticalArrangement = Arrangement.spacedBy(Dimens.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item?.caption?.let {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color.Black.copy(alpha = 0.6f),
                content = { Text(it, Modifier.padding(Dimens.space12), color = Color.White) },
            )
        }
        when {
            linkedPost != null -> LinkedPostToolbar(linkedPost, capabilities, onComments, onLinkedPostEvent)
            hasComments -> OrbitFilledTonalButton(onClick = onComments, content = { Text(stringResource(DsRes.string.comments)) })
        }
    }
}

/**
 * Apollo's linked-album toolbar: media opened from a link in a post's self text keeps that post's votes,
 * Save, Comments (back to the post) and Share.
 */
@Composable
private fun LinkedPostToolbar(post: Post, capabilities: SourceCapabilities, onComments: () -> Unit, onEvent: (MediaViewerEvent) -> Unit) {
    var sharing by remember { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = Color.Black.copy(alpha = 0.6f), contentColor = Color.White) {
        Row(Modifier.padding(horizontal = Dimens.space4), verticalAlignment = Alignment.CenterVertically) {
            VoteControls(
                post.score,
                post.vote,
                canVote = capabilities.canVote,
                canDownvote = capabilities.canDownvote,
                onVote = { onEvent(MediaViewerEvent.VoteLinkedPost(it)) },
            )
            if (capabilities.canSave) {
                OrbitIconButton(
                    onClick = { onEvent(MediaViewerEvent.ToggleSaveLinkedPost) },
                    content = { Icon(Icons.Filled.Star, stringResource(if (post.isSaved) DsRes.string.action_unsave else DsRes.string.action_save), tint = if (post.isSaved) OrbitColors.Save else Color.White) },
                )
            }
            OrbitTextButton(
                onClick = onComments,
                content = { Text(pluralStringResource(DsRes.plurals.comment_count, post.commentCount, compactCount(post.commentCount)), color = Color.White) },
            )
            OrbitIconButton(onClick = { sharing = true }, content = { Icon(Icons.Filled.Share, stringResource(DsRes.string.action_share)) })
        }
    }
    if (sharing) {
        ShareSheet(post.shareContent(), onDismiss = { sharing = false }, onCopied = { onEvent(MediaViewerEvent.LinkCopied) }, title = post.title)
    }
}

/**
 * Apollo-Reborn's upward flick: the post's comments in a sheet over the still-playing media. The sheet runs
 * the post screen without its header media (the media is right behind it). Opening anything from it closes
 * the viewer, and its back closes the sheet.
 */
@Composable
fun CommentsSheet(postId: String, onGoTo: (Screen) -> Unit, onDismiss: () -> Unit) {
    OrbitBottomSheet(onDismiss = onDismiss) {
        CircuitContent(
            screen = PostScreen(postId, showMedia = false),
            modifier = Modifier.fillMaxWidth().fillMaxHeight(COMMENTS_SHEET_HEIGHT),
            onNavEvent = { event ->
                when (event) {
                    is NavEvent.GoTo -> onGoTo(event.screen)
                    is NavEvent.Pop -> onDismiss()
                    else -> Unit
                }
            },
        )
    }
}

/** The comments sheet's height, as a share of the window (Apollo's "large" detent). */
private const val COMMENTS_SHEET_HEIGHT = 0.9f

/**
 * A full-size image on the black backdrop. The feed's preview ([MediaItem.posterUrl], usually already
 * cached) stands in until the full image arrives, so the opening zoom never shows an empty frame.
 * Animated images (GIF files) play, looping.
 */
@Composable
private fun ViewerImage(item: MediaItem, modifier: Modifier) {
    val context = LocalPlatformContext.current
    val request = remember(item.url, context) { ImageRequest.Builder(context).data(item.url).animate(true).build() }
    AsyncImage(
        model = request,
        contentDescription = item.caption,
        placeholder = item.posterUrl?.let { rememberAsyncImagePainter(it) },
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

/**
 * What hosted media (an Imgur album, RedGIFs, Streamable) shows before its files arrive: its cover
 * under a loading indicator, or why it couldn't load (no Imgur client ID, a removed video) with Try again and
 * Open in browser.
 */
@Composable
fun HostedPlaceholder(state: MediaViewerState, modifier: Modifier = Modifier) {
    val source = state.hosted ?: return
    val uriHandler = LocalUriHandler.current
    Box(modifier, contentAlignment = Alignment.Center) {
        AsyncImage(source.coverUrl ?: source.cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, alpha = if (state.hostedFailure != null) 0.3f else 1f)
        when {
            state.hostedFailure != null -> Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.padding(Dimens.space24).widthIn(max = 480.dp),
            ) {
                Column(
                    Modifier.padding(Dimens.space16),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.space12),
                ) {
                    Text(
                        stringResource(if (source.host == MediaHost.ImgurAlbum) Res.string.hosted_album_failed_title else Res.string.hosted_video_failed_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        failureMessage(state.hostedFailure),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                        OrbitOutlinedButton(
                            onClick = { uriHandler.openUri(source.url) },
                            content = { Text(stringResource(Res.string.hosted_open_in_browser)) },
                        )
                        OrbitButton(
                            onClick = { state.eventSink(MediaViewerEvent.RetryHosted) },
                            content = { Text(stringResource(Res.string.hosted_try_again)) },
                        )
                    }
                }
            }
            else -> MediaLoadingIndicator(state.hostedLoading, size = OrbitLoadingSize.Large)
        }
    }
}

/** The host's own cover, for a page that came without one. */
private val HostedSource.cover get() = MediaStill.HostedCover(HostedMedia(host, id))

/** What the user is told about a failed lookup. */
@Composable
private fun failureMessage(failure: MediaFailure): String {
    val host = stringResource(
        when (failure.host) {
            MediaHost.ImgurAlbum -> Res.string.host_imgur
            MediaHost.RedGifs -> Res.string.host_redgifs
            MediaHost.Streamable -> Res.string.host_streamable
        },
    )
    return when (failure.error) {
        MediaError.MissingImgurKey -> stringResource(Res.string.hosted_error_missing_imgur_key)
        MediaError.KeyRejected -> stringResource(Res.string.hosted_error_key_rejected)
        MediaError.Removed -> stringResource(Res.string.hosted_error_removed, host)
        MediaError.RateLimited -> stringResource(Res.string.hosted_error_rate_limited, host)
        MediaError.StillProcessing -> stringResource(Res.string.hosted_error_still_processing, host)
        MediaError.Unreachable -> stringResource(Res.string.hosted_error_unreachable, host)
        MediaError.Empty -> stringResource(Res.string.hosted_error_empty, host)
        MediaError.Failed -> failure.status?.let { stringResource(Res.string.hosted_error_failed_status, host, it) }
            ?: stringResource(Res.string.hosted_error_failed, host)
    }
}

private const val DOUBLE_TAP_SCALE = 2.5f

/** 1x to 5x, with friction down to about 0.8x and up to about 5.5x while pinching (MOTION_AUDIT M18). */
private val ZOOM_LIMITS = ZoomLimits(min = 1f, max = 5f, underTravel = 0.2f, overTravel = 0.5f)

/**
 * The image that flies between the tapped thumbnail and the viewer (shared element [key]): the item's
 * preview, and over it a video as soon as it plays (one opened mid-play starts from the frame the thumbnail
 * was on), cropped like the thumbnail and fitted to the media's shape. It's only drawn while [visible] (a flight is running, or a [drag] is
 * starting one); at rest
 * the pager shows the real media in the same place. When the source gives no size (Lemmy and PieFed often
 * don't), the shape comes from the image itself once it loads, so the flight lands where the page shows the
 * media instead of filling the screen and then shrinking.
 */
@Composable
fun FlightImage(key: Any, item: MediaItem?, hosted: HostedSource?, visible: Boolean, drag: FlightDrag, modifier: Modifier = Modifier) {
    val source = item?.takeIf { it.isVideo }?.videoSource()
    HoldVideoStill(source)
    val url = item?.posterUrl ?: item?.url?.takeUnless { item.isVideo } ?: hosted?.coverUrl
    val (w, h) = when {
        item != null && item.width > 0 && item.height > 0 -> item.width to item.height
        hosted != null -> hosted.coverWidth to hosted.coverHeight
        else -> 0 to 0
    }
    var loaded by remember(url) { mutableStateOf<Size?>(null) }
    val ratio = when {
        w > 0 && h > 0 -> w.toFloat() / h
        else -> loaded?.takeIf { it.isSpecified && it.width > 0f && it.height > 0f }?.let { it.width / it.height }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val fit = if (ratio != null) Modifier.aspectRatio(ratio) else Modifier.fillMaxSize()
        Box(
            fit.orbitDraggedElement(key, drag).graphicsLayer { alpha = if (visible) 1f else 0f },
            content = {
                RemoteImage(
                    url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().videoInFlight(source),
                    // No poster: the same frame or host's cover the thumbnail shows.
                    still = source?.let { MediaStill.VideoFrame(it.url) } ?: hosted?.cover,
                    onLoaded = { loaded = it },
                )
            },
        )
    }
}
