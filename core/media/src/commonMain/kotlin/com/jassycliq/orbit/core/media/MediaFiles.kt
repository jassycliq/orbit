package com.jassycliq.orbit.core.media

import com.jassycliq.orbit.core.model.SaveKind

private val KNOWN_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "mp4")

/**
 * The file name a saved item gets: the URL's last path segment (the post id for v.redd.it, whose files
 * are all called DASH_720.mp4 and the like), with an extension from the server's [mimeType] or the URL.
 */
fun mediaFileName(url: String, kind: SaveKind, mimeType: String?): String {
    val segments = url.substringAfter("://").substringBefore('?').substringBefore('#').split('/').drop(1).filter { it.isNotBlank() }
    val last = segments.lastOrNull().orEmpty()
    val rawBase = if (hostOf(url) == "v.redd.it") segments.firstOrNull() else last.substringBeforeLast('.')
    val base = rawBase.orEmpty().filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(64).ifBlank { "orbit" }
    val urlExtension = last.substringAfterLast('.', "").lowercase().takeIf { it in KNOWN_EXTENSIONS }
    val extension = extensionForMime(mimeType) ?: urlExtension ?: if (kind == SaveKind.Image) "jpg" else "mp4"
    return "$base.${if (extension == "jpeg") "jpg" else extension}"
}

/** MIME type for a saved file name (what the gallery indexes it as). */
fun mimeTypeOf(fileName: String): String = when (fileName.substringAfterLast('.').lowercase()) {
    "png" -> "image/png"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "mp4" -> "video/mp4"
    else -> "image/jpeg"
}

private fun extensionForMime(mimeType: String?): String? {
    val mime = mimeType?.substringBefore(';')?.trim()?.lowercase() ?: return null
    return when (mime) {
        "image/jpeg", "image/jpg", "image/pjpeg" -> "jpg"
        "image/png" -> "png"
        "image/gif" -> "gif"
        "image/webp" -> "webp"
        "video/mp4" -> "mp4"
        else -> null
    }
}

/**
 * Where a v.redd.it video's separate audio track may live (Reddit has used each naming over the years);
 * empty for other hosts, whose files already carry their sound.
 */
fun redditAudioCandidates(videoUrl: String): List<String> {
    if (hostOf(videoUrl) != "v.redd.it") return emptyList()
    val id = videoUrl.substringAfter("://").substringBefore('?').split('/').getOrNull(1)?.takeIf { it.isNotBlank() } ?: return emptyList()
    return listOf("DASH_AUDIO_128.mp4", "DASH_AUDIO_64.mp4", "DASH_audio.mp4").map { "https://v.redd.it/$id/$it" }
}

/** The link "Share link" hands out: a v.redd.it stream becomes its short post-video link. */
fun shareableMediaUrl(url: String): String {
    if (hostOf(url) != "v.redd.it") return url
    val id = url.substringAfter("://").substringBefore('?').split('/').getOrNull(1)?.takeIf { it.isNotBlank() } ?: return url
    return "https://v.redd.it/$id"
}
