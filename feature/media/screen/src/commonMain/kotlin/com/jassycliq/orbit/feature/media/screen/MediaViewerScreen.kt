package com.jassycliq.orbit.feature.media.screen

import com.jassycliq.orbit.core.model.LinkRouter
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.jassycliq.orbit.core.navigation.FullWindowScreen
import com.jassycliq.orbit.core.navigation.LinkedMediaKey
import com.jassycliq.orbit.core.navigation.OverlayScreen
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
    /**
     * The media is the post's own (not a link in a comment), so it flies in from and back to the post's
     * thumbnail as the shared element `PostMediaKey(postId)`.
     */
    val fromPostMedia: Boolean = false,
    /**
     * Opened from a link in [postId]'s self text, on its comments page: the viewer keeps that post's toolbar
     * (votes, save, comments, share), and Comments goes back to the page it came from (Apollo's linked albums).
     */
    val fromPostLink: Boolean = false,
    /** The media shows in a comment or a post's text, and flies in from and back to its place there. */
    val linkedFrom: LinkedFrom? = null,
) : Screen, CommonParcelable, FullWindowScreen, OverlayScreen

/** Where media shows in a text: the shared element `LinkedMediaKey(ownerId, index)`. */
@CommonParcelize
data class LinkedFrom(val ownerId: String, val index: Int) : CommonParcelable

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
fun Media.toViewerScreen(startIndex: Int = 0, postId: String? = null): MediaViewerScreen? = when (this) {
    is Media.Hosted -> MediaViewerScreen(
        items = emptyList(),
        postId = postId,
        hosted = HostedSource(host, id, url, previewUrl, width, height),
        fromPostMedia = postId != null,
    )
    else -> toViewerItems()?.let { MediaViewerScreen(it, startIndex, postId, fromPostMedia = postId != null) }
}

/**
 * The viewer for media shown where a text links to it, which it flies out of; [from] null (blurred there) opens it
 * without a flight. [linkedPostId] as in [mediaViewerScreenFor].
 */
fun Media.toLinkedViewerScreen(from: LinkedMediaKey?, linkedPostId: String? = null): MediaViewerScreen? =
    toViewerScreen()?.copy(postId = linkedPostId, fromPostLink = linkedPostId != null, linkedFrom = from?.let { LinkedFrom(it.ownerId, it.index) })

/**
 * The viewer for a media link (in a comment, or opened from another app): images, Imgur pages and
 * gifv, Giphy and mp4 files directly; Imgur albums, RedGIFs and Streamable after a lookup in the viewer.
 * Null when [url] isn't media the viewer shows (v.redd.it needs its post; YouTube goes to its app).
 * [linkedPostId] is the post whose self text holds the link: the viewer then keeps that post's toolbar.
 */
fun mediaViewerScreenFor(url: String, linkedPostId: String? = null): MediaViewerScreen? {
    val linked = linkedPostId != null
    return when (val target = LinkRouter.route(url)) {
        is LinkTarget.Image ->
            MediaViewerScreen(listOf(MediaItem(target.url, isVideo = false, width = 0, height = 0)), postId = linkedPostId, fromPostLink = linked)
        is LinkTarget.Video ->
            MediaViewerScreen(listOf(MediaItem(target.url, isVideo = true, width = 0, height = 0, isGif = target.isGif)), postId = linkedPostId, fromPostLink = linked)
        is LinkTarget.Hosted -> MediaViewerScreen(
            emptyList(),
            postId = linkedPostId,
            hosted = HostedSource(target.media.host, target.media.id, target.url),
            fromPostLink = linked,
        )
        else -> null
    }
}
