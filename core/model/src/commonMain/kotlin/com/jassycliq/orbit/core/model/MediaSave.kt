package com.jassycliq.orbit.core.model

/** How a saved file is stored and labelled: Save Image, Save GIF or Download Video. */
enum class SaveKind { Image, Gif, Video }

/** One piece of media to save to the device's gallery (Pictures/Orbit or Movies/Orbit on Android). */
data class SaveRequest(val url: String, val kind: SaveKind)

/**
 * What a post's Save / Download menu item saves, for its label: a gallery or an Imgur album saves every
 * image, RedGIFs are silent loops (GIFs) and Streamable videos have sound. Null when there's nothing to save.
 */
fun Media.saveKind(): SaveKind? = when (this) {
    is Media.Image -> if (animated) SaveKind.Gif else SaveKind.Image
    is Media.Gallery -> SaveKind.Image
    is Media.Video -> if (isGif) SaveKind.Gif else SaveKind.Video
    is Media.Hosted -> when (host) {
        MediaHost.ImgurAlbum -> SaveKind.Image
        MediaHost.RedGifs -> SaveKind.Gif
        MediaHost.Streamable -> SaveKind.Video
    }
    is Media.Link, Media.None -> null
}

/** True when Save stores more than one file (Apollo's Save All Media), so the menu says "Save all". */
fun Media.savesSeveral(): Boolean = (this is Media.Gallery && images.size > 1) || (this is Media.Hosted && host == MediaHost.ImgurAlbum)

/** The files to save for media that needs no host lookup; [Media.Hosted] returns null (look it up first). */
fun Media.directSaveRequests(): List<SaveRequest>? = when (this) {
    is Media.Image -> listOf(SaveRequest(url, if (animated) SaveKind.Gif else SaveKind.Image))
    is Media.Gallery -> images.map { SaveRequest(it.url, if (it.animated) SaveKind.Gif else SaveKind.Image) }
    is Media.Video -> listOf(SaveRequest(url, if (isGif) SaveKind.Gif else SaveKind.Video))
    is Media.Hosted -> null
    is Media.Link, Media.None -> emptyList()
}

/** The link Share Album Link / Copy Link hands out for a post's media; null for text and link posts. */
fun Media.mediaLink(): String? = when (this) {
    is Media.Image -> url
    is Media.Video -> url
    is Media.Hosted -> url
    is Media.Gallery, is Media.Link, Media.None -> null
}

/** The result of saving several files: how many made it, and the last error if any failed. */
data class SaveOutcome(val saved: Int, val total: Int, val lastError: String? = null) {
    val allSaved: Boolean get() = total > 0 && saved == total
}

/** Share Album Link's link: a gallery's page (the post's link) or the Imgur album's; null for other posts. */
fun Post.albumLink(): String? = when (val m = media) {
    is Media.Gallery -> url.ifBlank { webUrl }.takeIf { m.images.size > 1 }
    is Media.Hosted -> m.url.takeIf { m.host == MediaHost.ImgurAlbum }
    else -> null
}
