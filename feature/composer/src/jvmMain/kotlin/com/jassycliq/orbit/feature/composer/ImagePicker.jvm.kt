package com.jassycliq.orbit.feature.composer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.jassycliq.orbit.core.model.PickedImage
import java.awt.FileDialog
import java.awt.Frame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val imageExtensions = setOf("jpg", "jpeg", "png", "gif", "webp")

@Composable
actual fun rememberImagePicker(onPicked: (PickedImage) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember(scope) {
        {
            val dialog = FileDialog(null as Frame?, "Choose an image", FileDialog.LOAD).apply {
                setFilenameFilter { _, name -> name.substringAfterLast('.', "").lowercase() in imageExtensions }
                isVisible = true // modal: returns once the user picks or cancels
            }
            dialog.files.firstOrNull()?.let { file ->
                scope.launch {
                    val bytes = runCatching { withContext(Dispatchers.IO) { file.readBytes() } }.getOrNull()
                    if (bytes != null) currentOnPicked(PickedImage(bytes, file.name, imageMimeType(file.name)))
                }
            }
        }
    }
}
