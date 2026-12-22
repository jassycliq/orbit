package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.jassycliq.orbit.core.model.MediaStill

/**
 * Network image with a tonal placeholder; [blurred] hides NSFW/spoiler previews until tapped. [animate] plays
 * an animated image (GIF) instead of showing its first frame. With no [url], [still] (for media that came
 * without a picture) shows a frame from its video or its host's cover; the app's image loader knows how to get
 * them (`:core:media`), and the tile stays blank where it can't. [onLoaded] gets the image's
 * own size once it loads, [onFailed] hears that it couldn't.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    blurred: Boolean = false,
    animate: Boolean = false,
    still: MediaStill? = null,
    onLoaded: ((Size) -> Unit)? = null,
    onFailed: (() -> Unit)? = null,
) {
    val context = LocalPlatformContext.current
    val model = remember(url, animate, still, context) {
        when {
            url == null -> still
            animate -> ImageRequest.Builder(context).data(url).animate(true).build()
            // The same image already in memory at another size (a thumbnail opening full screen) shows at once,
            // while the bigger one decodes, instead of an empty tile.
            else -> ImageRequest.Builder(context).data(url).placeholderMemoryCacheKey(url).build()
        }
    }
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        contentScale = contentScale,
        onSuccess = onLoaded?.let { loaded -> { loaded(it.painter.intrinsicSize) } },
        onError = onFailed?.let { failed -> { failed() } },
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (blurred) Modifier.blur(32.dp) else Modifier),
    )
}
