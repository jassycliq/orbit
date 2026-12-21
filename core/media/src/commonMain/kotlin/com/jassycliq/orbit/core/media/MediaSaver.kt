package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable

enum class SaveKind { Image, Gif, Video }

/** One piece of media to save to the device's gallery (Pictures/Orbit or Movies/Orbit on Android). */
data class SaveRequest(val url: String, val kind: SaveKind)

/**
 * Downloads media into the user's gallery. v.redd.it videos are saved with their sound: Reddit serves the
 * audio as a separate DASH track, so Android muxes the two back together.
 */
fun interface MediaSaver {
    /** Throws when the download or the write fails. */
    suspend fun save(request: SaveRequest)
}

@Composable
expect fun rememberMediaSaver(): MediaSaver
