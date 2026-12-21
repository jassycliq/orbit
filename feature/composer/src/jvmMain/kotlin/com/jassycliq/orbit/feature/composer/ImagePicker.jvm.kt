package com.jassycliq.orbit.feature.composer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.jassycliq.orbit.core.coroutines.LocalOrbitDispatchers
import com.jassycliq.orbit.core.model.PickedImage
import com.jassycliq.orbit.feature.composer.resources.Res
import com.jassycliq.orbit.feature.composer.resources.composer_choose_image
import java.awt.FileDialog
import java.awt.Frame
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

private val imageExtensions = setOf("jpg", "jpeg", "png", "gif", "webp")

@Composable
actual fun rememberImagePicker(onPicked: (PickedImage) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val io = LocalOrbitDispatchers.current.io
    val currentOnPicked by rememberUpdatedState(onPicked)
    val title = stringResource(Res.string.composer_choose_image)
    return remember(scope, io, title) {
        {
            val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD).apply {
                setFilenameFilter { _, name -> name.substringAfterLast('.', "").lowercase() in imageExtensions }
                isVisible = true // modal: returns once the user picks or cancels
            }
            dialog.files.firstOrNull()?.let { file ->
                scope.launch {
                    val bytes = withContext(io) { runCatching { file.readBytes() }.getOrNull() }
                    if (bytes != null) currentOnPicked(PickedImage(bytes, file.name, imageMimeType(file.name)))
                }
            }
        }
    }
}
