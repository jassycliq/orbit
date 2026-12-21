package com.jassycliq.orbit.feature.media.screen

import com.jassycliq.orbit.core.model.LinkRouter
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.jassycliq.orbit.core.navigation.FullWindowScreen
import com.slack.circuit.runtime.screen.Screen

/** Full-screen media viewer: images, albums (paged), and videos/GIFs. */
@CommonParcelize
data class MediaViewerScreen(
    val items: List<MediaItem>,
    val startIndex: Int = 0,
    /** When set, the viewer's comments action opens this post. */
    val postId: String? = null,
    /** Media behind a host's page (Imgur album, RedGIFs, Streamable) that loads when the viewer opens; [items] starts empty. */
    val hosted: HostedSource? = null,
    /** Where the tapped thumbnail sits in the window, so the viewer can zoom out of it. */
    val origin: MediaOrigin? = null,
) : Screen, CommonParcelable, FullWindowScreen

@CommonParcelize
data class MediaItem(
    val url: String,
    val isVideo: Boolean,
    val width: Int,
    val height: Int,
    val caption: String? = null,
    val posterUrl: String? = null,
    /** HLS playlist for videos; v.redd.it's progressive [url] has no audio track. */
    val hlsUrl: String? = null,
    /** GIFs (served as mp4) loop silently and have no volume control. */
    val isGif: Boolean = false,
) : CommonParcelable

/** A page on a media host: [coverUrl] (Reddit's preview, when there is one) shows while it loads. */
@CommonParcelize
data class HostedSource(
    val host: MediaHost,
    val id: String,
    val url: String,
    val coverUrl: String? = null,
    val coverWidth: Int = 0,
    val coverHeight: Int = 0,
) : CommonParcelable

/** A thumbnail's bounds in window pixels. */
@CommonParcelize
data class MediaOrigin(val left: Float, val top: Float, val width: Float, val height: Float) : CommonParcelable

/** Builds the viewer arguments for a post's media; null when there's nothing to view. */
fun Media.toViewerItems(): List<MediaItem>? = when (this) {
    // Images carry their feed preview as the poster: the viewer shows it while the full image loads.
    is Media.Image -> listOf(MediaItem(url, false, width, height, posterUrl = previewUrl))
    is Media.Gallery -> images.mapIndexed { i, img ->
        MediaItem(img.url, false, img.width, img.height, captions.getOrNull(i), posterUrl = img.previewUrl)
    }
    is Media.Video -> listOf(MediaItem(url, true, width, height, posterUrl = posterUrl, hlsUrl = hlsUrl, isGif = isGif))
    is Media.Hosted, is Media.Link, Media.None -> null
}

/** The viewer for a post's media (albums load in the viewer); null when there's nothing to view. */
fun Media.toViewerScreen(startIndex: Int = 0, postId: String? = null, origin: MediaOrigin? = null): MediaViewerScreen? = when (this) {
    is Media.Hosted -> MediaViewerScreen(
        items = emptyList(),
        postId = postId,
        hosted = HostedSource(host, id, url, previewUrl, width, height),
        origin = origin,
    )
    else -> toViewerItems()?.let { MediaViewerScreen(it, startIndex, postId, origin = origin) }
}

/**
 * The viewer for a media link (in a comment, or opened from another app): images, Imgur pages and
 * gifv, Giphy and mp4 files directly; Imgur albums, RedGIFs and Streamable after a lookup in the viewer.
 * Null when [url] isn't media the viewer shows (v.redd.it needs its post; YouTube goes to its app).
 */
fun mediaViewerScreenFor(url: String, postId: String? = null): MediaViewerScreen? = when (val target = LinkRouter.route(url)) {
    is LinkTarget.Image -> MediaViewerScreen(listOf(MediaItem(target.url, isVideo = false, width = 0, height = 0)), postId = postId)
    is LinkTarget.Video -> MediaViewerScreen(listOf(MediaItem(target.url, isVideo = true, width = 0, height = 0, isGif = target.isGif)), postId = postId)
    is LinkTarget.Hosted -> MediaViewerScreen(emptyList(), postId = postId, hosted = HostedSource(target.media.host, target.media.id, target.url))
    else -> null
}
