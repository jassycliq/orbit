package com.jassycliq.orbit.core.coil.media3

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage

/**
 * A playing video's one picture. However many places compose it, there is a single surface behind it: it sits in the
 * place composed last and goes back to the one before when that leaves. Built from a player on Android (`PlayerStage`).
 */
@Stable
interface VideoStage {
    /**
     * A place for the picture. It draws nothing while the video has no frame yet or is in another place;
     * [onShowing] says which, so the caller can draw a still there meanwhile.
     */
    @Composable
    fun Content(modifier: Modifier, contentScale: ContentScale, onShowing: (Boolean) -> Unit)
}

/**
 * Coil's [AsyncImage] for anything that may also play. [model] is what Coil loads: a picture, a GIF, a video's
 * poster or a [VideoStill]. With a [stage], its video takes over in the same spot once it has a frame there, and
 * the still comes back whenever the video is somewhere else.
 */
@Composable
fun AsyncMedia(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    stage: VideoStage? = null,
    contentScale: ContentScale = ContentScale.Fit,
) {
    var showing by remember(stage) { mutableStateOf(false) }
    // The still sizes the box and keeps its description even while the video covers it.
    Box(modifier, propagateMinConstraints = true) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = Modifier.drawWithContent { if (!showing) drawContent() },
        )
        stage?.Content(Modifier.matchParentSize(), contentScale) { showing = it }
    }
}
