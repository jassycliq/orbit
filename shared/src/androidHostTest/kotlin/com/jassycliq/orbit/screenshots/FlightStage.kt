@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.screenshots

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.createChildTransition
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import com.jassycliq.orbit.core.designsystem.components.OrbitSharedElementLayout
import com.jassycliq.orbit.core.designsystem.components.OverlayUnderlay
import com.jassycliq.orbit.core.media.VideoEngine
import com.jassycliq.orbit.core.media.VideoPlayer
import com.jassycliq.orbit.core.media.VideoPreload
import com.jassycliq.orbit.core.media.VideoSource
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.ProvideStaticAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
import org.robolectric.annotation.Config

/** An overlay the way OverlayNavDecoration opens it: over [from], which only gives up what flies. */
@Composable
internal fun Overlay(open: Boolean, from: @Composable () -> Unit, to: @Composable () -> Unit) {
    OrbitSharedElementLayout {
        val transition = updateTransition(open)
        OverlayUnderlay(transition.createChildTransition { if (it) EnterExitState.PostExit else EnterExitState.Visible }) {
            ProvideStaticAnimatedTransitionScope(Navigation, content = { from() })
        }
        transition.AnimatedVisibility(visible = { it }, enter = fadeIn(), exit = fadeOut()) {
            ProvideAnimatedTransitionScope(Navigation, this) { to() }
        }
    }
}

/** Robolectric has no decoder, so a stand-in player draws a plain color: red until a test changes the [picture]. */
internal class SolidEngine : VideoEngine {
    var picture by mutableStateOf(Color.Red)

    override fun createPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer = SolidPlayer(picture = { picture })
    override fun preload(source: VideoSource, startPositionMs: Long) = VideoPreload.None
}

internal class SolidPlayer(private val picture: () -> Color) : VideoPlayer() {
    init {
        aspectRatio = 16f / 9f
    }

    @Composable
    override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) {
        LaunchedEffect(Unit) { onDrawingChange(true) }
        Box(modifier.fillMaxSize().background(picture()))
    }

    override fun captureFrame(): ImageBitmap =
        Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888).apply { eraseColor(picture().toArgb()) }.asImageBitmap()

    override fun play() = Unit
    override fun pause() = Unit
    override fun updateMuted(muted: Boolean) = Unit
    override fun seekTo(positionMs: Long) = Unit
    override fun updateSpeed(speed: Float) = Unit
    override fun updateLoop(loop: Boolean) = Unit
    override fun refresh() = Unit
    override fun release() = Unit
}
