package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A media player's seek bar, for controls that sit on the picture. The part that has played is a wave that rolls
 * while the media is [playing] and settles into a straight line when it pauses or a finger takes the playhead; the
 * playhead then grows, and [timeLabel] rides above the finger. Positions run from 0 to 1.
 *
 * [progress] is read while drawing, so it may change every frame without recomposing. A drag that starts on the
 * playhead moves it from where it is; one that starts elsewhere, or a tap, brings it to the finger. [onScrub]
 * follows the finger and [onScrubFinished] ends the scrub, also when the bar goes away under it. [scrubbing] is
 * whether a scrub is running, which includes one the bar didn't start (a drag across the picture). Up and down
 * drags are left to whatever is behind the bar.
 *
 * The time label draws above the bar's own bounds; leave [OrbitScrubBarDefaults.LabelSpace] free there.
 */
@Composable
fun OrbitScrubBar(
    progress: () -> Float,
    playing: Boolean,
    scrubbing: Boolean,
    timeLabel: (Float) -> String,
    contentDescription: String,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    // Light in every theme, and from the wallpaper when the theme is: the bar always sits on a darkened picture.
    val color = MaterialTheme.colorScheme.primaryFixedDim
    val trackColor = LocalContentColor.current.copy(alpha = TRACK_ALPHA)
    val haptics = LocalHapticFeedback.current
    val currentProgress by rememberUpdatedState(progress)
    val currentTimeLabel by rememberUpdatedState(timeLabel)
    val currentOnScrub by rememberUpdatedState(onScrub)
    val currentOnScrubFinished by rememberUpdatedState(onScrubFinished)
    val label by remember { derivedStateOf { currentTimeLabel(currentProgress()) } }
    var pressed by remember { mutableStateOf(false) }
    val grabbed = pressed || scrubbing
    val playheadHeight by animateDpAsState(if (grabbed) GRABBED_PLAYHEAD else RESTING_PLAYHEAD, OrbitMotion.fastSpatial())
    val waving = playing && !grabbed
    val wave by animateFloatAsState(if (waving) 1f else 0f, OrbitMotion.defaultSpatial())
    val phase = rememberWavePhase(rolling = waving)

    fun step(by: Float) {
        currentOnScrub((currentProgress() + by).coerceIn(0f, 1f))
        currentOnScrubFinished()
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(Dimens.touchTarget)
            // The line starts near the window's edges, where a drag would otherwise be the system's back.
            .excludeFromSystemGestures()
            .semantics {
                this.contentDescription = contentDescription
                stateDescription = label
                // Whole percents: the exact position would be news to accessibility services on every frame.
                progressBarRangeInfo = ProgressBarRangeInfo((currentProgress() * 100).roundToInt() / 100f, 0f..1f)
                if (enabled) {
                    setProgress { target ->
                        currentOnScrub(target.coerceIn(0f, 1f))
                        currentOnScrubFinished()
                        true
                    }
                } else {
                    disabled()
                }
            }
            .onKeyEvent { event ->
                val by = when (event.key) {
                    Key.DirectionLeft -> -KEY_STEP
                    Key.DirectionRight -> KEY_STEP
                    else -> return@onKeyEvent false
                }
                if (enabled && event.type == KeyEventType.KeyDown) step(by)
                enabled
            }
            .focusable(enabled)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    // Not a tap on the picture behind.
                    down.consume()
                    val width = size.width.toFloat()
                    val grab = grabOffset(down.position.x, currentProgress() * width, GRAB_REACH.toPx())
                    var moving = false
                    var slop = 0f
                    pressed = true
                    fun scrubTo(x: Float) {
                        val target = scrubFraction(x + grab, width)
                        // A tick as the playhead meets either end of the video.
                        if (moving && (target == 0f || target == 1f) && currentProgress() != target) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        }
                        moving = true
                        currentOnScrub(target)
                    }
                    try {
                        val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                            change.consume()
                            // A held playhead sets off from where it is instead of jumping the slop.
                            if (grab != 0f) slop = change.position.x - down.position.x - overSlop
                        }
                        if (drag != null) {
                            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            scrubTo(drag.position.x - slop)
                            horizontalDrag(drag.id) { change ->
                                if (change.positionChange() != Offset.Zero) scrubTo(change.position.x - slop)
                                change.consume()
                            }
                        } else {
                            val up = currentEvent.changes.firstOrNull { it.id == down.id }
                            val tapped = up != null && !up.pressed && !up.isConsumed &&
                                (up.position - down.position).getDistance() < viewConfiguration.touchSlop
                            if (tapped) scrubTo(down.position.x - grab)
                        }
                    } finally {
                        pressed = false
                        if (moving) currentOnScrubFinished()
                    }
                }
            }
            .drawWithCache {
                val line = Path()
                val stroke = Stroke(LINE_THICKNESS.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    val middle = size.height / 2
                    val playhead = size.width * progress().coerceIn(0f, 1f)
                    val gap = PLAYHEAD_GAP.toPx()
                    if (playhead > gap) {
                        line.rewind()
                        line.addWave(playhead - gap, middle, WAVE_HEIGHT.toPx() * wave, WAVE_LENGTH.toPx(), phase.floatValue, WAVE_STEP.toPx())
                        drawPath(line, color, style = stroke)
                    }
                    if (playhead + gap < size.width) {
                        drawLine(trackColor, Offset(playhead + gap, middle), Offset(size.width, middle), stroke.width, StrokeCap.Round)
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(playhead - stroke.width / 2, middle - playheadHeight.toPx() / 2),
                        size = Size(stroke.width, playheadHeight.toPx()),
                        cornerRadius = CornerRadius(stroke.width / 2),
                    )
                }
            },
        content = { TimeLabel(label, visible = scrubbing, progress = progress) },
    )
}

object OrbitScrubBarDefaults {
    /** The room the time label takes above the bar at the default font size. */
    val LabelSpace = 48.dp
}

/** How far the wave has rolled, in waves. It stands still under "Remove animations", like every spring in [OrbitMotion]. */
@Composable
private fun rememberWavePhase(rolling: Boolean): FloatState {
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(rolling) {
        if (!rolling || coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                phase.floatValue = (phase.floatValue + (now - last) / WAVE_PERIOD_NANOS) % 1f
                last = now
            }
        }
    }
    return phase
}

/** A sine from 0 to [end] around [middle], which starts flat so the line's round end stays put. */
private fun Path.addWave(end: Float, middle: Float, height: Float, length: Float, phase: Float, step: Float) {
    moveTo(0f, middle)
    if (height != 0f) {
        var x = step
        while (x < end) {
            val rise = (x / (length / 2)).coerceAtMost(1f)
            lineTo(x, middle + sin((x / length - phase) * 2 * PI).toFloat() * height * rise)
            x += step
        }
    }
    lineTo(end, middle + sin((end / length - phase) * 2 * PI).toFloat() * height * (end / (length / 2)).coerceAtMost(1f))
}

/** The time under the finger, above the finger. It grows out of the playhead and stays within the bar's ends. */
@Composable
private fun TimeLabel(text: String, visible: Boolean, progress: () -> Float) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, OrbitMotion.fastEffects())
    val scale by animateFloatAsState(if (visible) 1f else LABEL_START_SCALE, OrbitMotion.fastSpatial())
    val shown by remember { derivedStateOf { alpha > 0f } }
    if (!visible && !shown) return
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_FIGURES),
        color = MaterialTheme.colorScheme.onPrimaryFixed,
        maxLines = 1,
        modifier = Modifier
            .layout { measurable, constraints ->
                val label = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity))
                val bar = constraints.maxWidth
                layout(0, 0) {
                    val x = (bar * progress() - label.width / 2f).roundToInt().coerceIn(0, (bar - label.width).coerceAtLeast(0))
                    label.place(x, -label.height - LABEL_GAP.roundToPx())
                }
            }
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 1.5f)
            }
            .background(MaterialTheme.colorScheme.primaryFixedDim, CircleShape)
            .padding(horizontal = Dimens.space12, vertical = Dimens.space4)
            // The bar says it already.
            .clearAndSetSemantics {},
    )
}

/** Digits that are all equally wide, so a running time doesn't jitter. */
const val TABULAR_FIGURES = "tnum"

/** How far the playhead is from a finger that lands at [x]: kept while dragging if it's within [reach], else none. */
internal fun grabOffset(x: Float, playhead: Float, reach: Float): Float = (playhead - x).takeIf { abs(it) <= reach } ?: 0f

/** The part of the video at [x] on a bar [width] wide. */
internal fun scrubFraction(x: Float, width: Float): Float = if (width > 0f) (x / width).coerceIn(0f, 1f) else 0f

private val LINE_THICKNESS = 4.dp
private val RESTING_PLAYHEAD = 20.dp
private val GRABBED_PLAYHEAD = 36.dp
private val PLAYHEAD_GAP = 6.dp
private val WAVE_HEIGHT = 3.5.dp
private val WAVE_LENGTH = 32.dp
private val WAVE_STEP = 1.5.dp
private const val WAVE_PERIOD_NANOS = 1_100_000_000f
private val GRAB_REACH = 24.dp
private val LABEL_GAP = 4.dp
private const val LABEL_START_SCALE = 0.8f
private const val TRACK_ALPHA = 0.35f
private const val KEY_STEP = 0.05f
