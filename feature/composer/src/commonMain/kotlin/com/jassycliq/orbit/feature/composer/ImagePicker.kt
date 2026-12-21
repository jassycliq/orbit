package com.jassycliq.orbit.feature.composer

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.model.PickedImage

/**
 * Returns a launcher for the platform image picker: the Android photo picker, or a file dialog on
 * desktop. [onPicked] runs on the main thread once the bytes are read; cancelling calls nothing.
 */
@Composable
expect fun rememberImagePicker(onPicked: (PickedImage) -> Unit): () -> Unit

internal fun imageMimeType(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
    "png" -> "image/png"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "heic" -> "image/heic"
    else -> "image/jpeg"
}
