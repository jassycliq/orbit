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

/**
 * Network image with a tonal placeholder; [blurred] hides NSFW/spoiler previews until tapped. [animate] plays
 * an animated image (GIF) instead of showing its first frame. [onLoaded] gets the image's own size once it loads.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    blurred: Boolean = false,
    animate: Boolean = false,
    onLoaded: ((Size) -> Unit)? = null,
) {
    val context = LocalPlatformContext.current
    val model = remember(url, animate, context) {
        if (animate) ImageRequest.Builder(context).data(url).animate(true).build() else url
    }
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        contentScale = contentScale,
        onSuccess = onLoaded?.let { loaded -> { loaded(it.painter.intrinsicSize) } },
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(if (blurred) Modifier.blur(32.dp) else Modifier),
    )
}
