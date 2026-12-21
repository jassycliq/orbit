package com.jassycliq.orbit.feature.media.screen

import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/** Full-screen media viewer: images, albums (paged), and videos/GIFs. */
@CommonParcelize
data class MediaViewerScreen(
    val items: List<MediaItem>,
    val startIndex: Int = 0,
    /** When set, the viewer's comments action opens this post. */
    val postId: String? = null,
) : Screen, CommonParcelable

@CommonParcelize
data class MediaItem(
    val url: String,
    val isVideo: Boolean,
    val width: Int,
    val height: Int,
    val caption: String? = null,
    val posterUrl: String? = null,
) : CommonParcelable

/** Builds the viewer arguments for a post's media; null when there's nothing to view. */
fun Media.toViewerItems(): List<MediaItem>? = when (this) {
    is Media.Image -> listOf(MediaItem(url, false, width, height))
    is Media.Gallery -> images.mapIndexed { i, img ->
        MediaItem(img.url, false, img.width, img.height, captions.getOrNull(i))
    }
    is Media.Video -> listOf(MediaItem(url, true, width, height, posterUrl = posterUrl))
    is Media.Link, Media.None -> null
}
