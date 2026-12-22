package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntSize
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.model.FoldAnimation
import kotlin.math.sin

/** The animation picked in Settings for folding and unfolding; provided in OrbitApp. */
val LocalFoldAnimation = staticCompositionLocalOf { FoldAnimation.SlideOpen }

/** The shell's [FoldMotion], for the parts that move with it; null outside the tab shell. */
val LocalFoldMotion = compositionLocalOf<FoldMotion?> { null }

/**
 * The one motion of a fold or unfold. The new layout is composed and measured once, at its final size, and only drawn
 * on its way there: nothing reflows, and touches land where things are coming to rest.
 *
 * [openness] runs from 0 (the narrow layout: a bottom bar, one page) to 1 (the wide one: a rail, panes). It belongs to
 * both layouts, so folding again half way through an unfold carries on from the same point at the same speed.
 */
@Stable
class FoldMotion internal constructor(open: Boolean) {
    internal var openness by mutableFloatStateOf(if (open) 1f else 0f)
        private set
    private var velocity = 0f
    internal var open by mutableStateOf(open)
        private set
    internal var animation by mutableStateOf(FoldAnimation.None)
        private set

    /** The record of the page that came out of the pane on this fold, while its list slides off beside it. */
    private var pageFromPane by mutableStateOf<String?>(null)

    /** The page on show went into the pane on this unfold, so that is what stays in view. */
    private var pageIntoPane = false

    // Where things sit in the shell. Written while placing and read while drawing, right after.
    private var shell: LayoutCoordinates? = null
    private var railWidth = 0f
    private var paneLeft = 0f
    private var paneShare = DEFAULT_PANE_SHARE
    internal var contentLeft = 0f
        private set
    internal var contentBottom = 0f
        private set

    /** Under way: the layout isn't drawn at rest yet. */
    internal val isMoving: Boolean get() = openness != if (open) 1f else 0f

    /** How far the new layout has come, whichever way it's going. */
    internal val progress: Float get() = if (open) openness else 1f - openness

    /** What the unfolding layout slides in from: the left edge of whatever was filling the screen. */
    internal val slideFrom: Float get() = if (pageIntoPane && paneLeft > 0f) paneLeft else contentLeft

    /** Folding without a page from the pane, the list slides over the gap the rail leaves. */
    internal val railGap: Float get() = if (pageFromPane == null) railWidth else 0f

    /** Call while composing, before what it moves: the layout just became [open] and animates there. */
    internal fun turn(open: Boolean, animation: FoldAnimation) {
        this.open = open
        this.animation = animation
        pageFromPane = null
        pageIntoPane = false
        if (animation == FoldAnimation.None) {
            openness = if (open) 1f else 0f
            velocity = 0f
        }
    }

    internal suspend fun run(spec: FiniteAnimationSpec<Float>) {
        if (isMoving) {
            animate(openness, if (open) 1f else 0f, velocity, spec) { value, speed ->
                openness = value
                velocity = speed
            }
        }
        velocity = 0f
        pageFromPane = null
    }

    /** The page on show moved into the pane beside its list. */
    fun pageWentBeside() {
        pageIntoPane = true
    }

    /** What was in the pane is now the page on record [key]. */
    fun pageCameOut(key: String) {
        pageFromPane = key
    }

    /** The page on record [key] is sliding out of its pane, with the list still in view to its left. */
    fun showsListBeside(key: String): Boolean = pageFromPane == key && animation == FoldAnimation.SlideOpen && !open && isMoving

    /** Where the page on record [key] is, as a share of the width; its list ends there. */
    internal fun pageOffset(key: String): Float = if (showsListBeside(key)) openness * paneShare else 0f

    internal fun placeShell(coordinates: LayoutCoordinates) {
        shell = coordinates
    }

    internal fun placeContent(coordinates: LayoutCoordinates) {
        val shell = shell?.takeIf { it.isAttached } ?: return
        val bounds = shell.localBoundingBoxOf(coordinates, clipBounds = false)
        contentLeft = bounds.left
        contentBottom = bounds.bottom
        if (open) railWidth = bounds.left
    }

    internal fun placePane(coordinates: LayoutCoordinates) {
        val shell = shell?.takeIf { it.isAttached } ?: return
        if (!open || shell.size.width == 0) return
        paneLeft = shell.localPositionOf(coordinates, Offset.Zero).x
        paneShare = paneLeft / shell.size.width
    }
}

/**
 * The [FoldMotion] of a shell whose layout is [open] (has the room for a rail) or not. It animates the way
 * [LocalFoldAnimation] says; with the system's animations off, and when the window only rotated (the system animates
 * that), the new layout is just there.
 */
@Composable
fun rememberFoldMotion(open: Boolean): FoldMotion {
    val motion = remember { FoldMotion(open) }
    val picked = LocalFoldAnimation.current
    val animated = (rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f) > 0f
    val window = LocalWindowInfo.current.containerSize
    val last = remember { LastWindow(window) }
    if (open != motion.open) motion.turn(open, if (animated && !isRotation(last.size, window)) picked else FoldAnimation.None)
    last.size = window
    LaunchedEffect(motion, motion.open) { motion.run(OrbitMotion.fold(motion.animation, opening = motion.open)) }
    return motion
}

private class LastWindow(var size: IntSize)

/** The same window on its side, rather than another screen. */
internal fun isRotation(from: IntSize, to: IntSize): Boolean = from != to && from.width == to.height && from.height == to.width

/** Draws the shell on its way between the narrow and the wide layout. */
@Composable
fun Modifier.foldShell(motion: FoldMotion): Modifier {
    // What a layout still on its way leaves open; the pages' own color, so it reads as more of them.
    val background = MaterialTheme.colorScheme.background
    val hinge = LocalWindowAdaptiveInfo.current.windowPosture.hingeList.firstOrNull { it.isVertical }?.bounds?.center?.x
    val whole = rememberGraphicsLayer()
    val left = rememberGraphicsLayer()
    val right = rememberGraphicsLayer()
    return onPlaced(motion::placeShell).drawWithContent {
        when {
            !motion.isMoving -> drawContent()
            motion.animation == FoldAnimation.SettleIn -> settleIn(whole, background, motion.progress)
            motion.animation == FoldAnimation.Book -> {
                drawRect(Color.Black)
                whole.record { this@drawWithContent.drawContent() }
                // The phone's own way: the inner screen's outer edges come toward you with the crease behind them, and
                // the cover swings shut about the hinge on its left, its free edge toward you.
                val angle = BOOK_ANGLE * (1f - motion.progress)
                if (motion.open) {
                    val spine = hinge ?: (size.width / 2f)
                    turnPage(whole, left, 0f, spine, spine, angle)
                    turnPage(whole, right, spine, size.width, spine, -angle)
                } else {
                    turnPage(whole, right, 0f, size.width, 0f, -angle)
                }
            }
            motion.open -> {
                drawRect(background)
                translate(left = -motion.slideFrom * (1f - motion.openness)) { this@drawWithContent.drawContent() }
            }
            else -> {
                drawRect(background)
                // The page fills the space above the bar while the bar rises into place.
                val bar = motion.contentBottom
                clipRect(bottom = bar) { translate(left = motion.railGap * motion.openness) { this@drawWithContent.drawContent() } }
                translate(top = (size.height - bar) * motion.openness) { clipRect(top = bar) { this@drawWithContent.drawContent() } }
            }
        }
    }
}

private fun ContentDrawScope.settleIn(whole: GraphicsLayer, background: Color, progress: Float) {
    drawRect(background)
    whole.record { this@settleIn.drawContent() }
    whole.alpha = progress.coerceIn(0f, 1f)
    whole.scaleX = SETTLE_SCALE + (1f - SETTLE_SCALE) * progress
    whole.scaleY = whole.scaleX
    drawLayer(whole)
}

/**
 * Draws [whole] between [from] and [to], turned [angle] degrees about [spine] (positive lifts its left side
 * toward you) and darker the more it's turned.
 */
private fun DrawScope.turnPage(whole: GraphicsLayer, page: GraphicsLayer, from: Float, to: Float, spine: Float, angle: Float) {
    page.record {
        clipRect(left = from, right = to) {
            drawLayer(whole)
            drawRect(Color.Black, alpha = (BOOK_SHADE * sin(kotlin.math.abs(angle) * kotlin.math.PI.toFloat() / 180f)).coerceIn(0f, 1f))
        }
    }
    page.pivotOffset = Offset(spine, size.height / 2f)
    page.cameraDistance = BOOK_CAMERA
    page.rotationY = angle
    drawLayer(page)
}

/** Marks the space the screens get beside the rail or above the bar. */
fun Modifier.foldContent(motion: FoldMotion): Modifier = onPlaced(motion::placeContent)

/** Marks the detail pane, which is where the open page slides to and from. */
@Composable
internal fun Modifier.foldPane(): Modifier = LocalFoldMotion.current?.let { onPlaced(it::placePane) } ?: this

/** Moves the page on record [key] as it slides out of its pane to fill the screen. */
fun Modifier.foldPage(motion: FoldMotion, key: String): Modifier = graphicsLayer { translationX = size.width * motion.pageOffset(key) }

/** Keeps the list that page [key] came from attached to its left edge. */
fun Modifier.foldListBeside(motion: FoldMotion, key: String): Modifier =
    graphicsLayer { translationX = size.width * (motion.pageOffset(key) - 1f) }

private const val DEFAULT_PANE_SHARE = 0.5f
private const val SETTLE_SCALE = 0.94f
private const val BOOK_ANGLE = 65f
private const val BOOK_SHADE = 0.55f
private const val BOOK_CAMERA = 24f
