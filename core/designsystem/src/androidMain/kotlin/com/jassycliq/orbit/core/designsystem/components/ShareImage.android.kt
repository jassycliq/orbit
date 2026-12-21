package com.jassycliq.orbit.core.designsystem.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import com.jassycliq.orbit.core.coroutines.LocalOrbitDispatchers
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import java.io.File
import kotlinx.coroutines.withContext

@Composable
actual fun rememberShareImage(): suspend (ImageBitmap) -> ShareImageResult {
    val context = LocalContext.current
    val io = LocalOrbitDispatchers.current.io
    return remember(context, io) {
        { image ->
            val uri = runSuspendCatching { withContext(io) { SharedImageProvider.write(context, image.asAndroidBitmap()) } }.getOrNull()
            if (uri == null) {
                ShareImageResult.Failed
            } else {
                val send = Intent(Intent.ACTION_SEND)
                    .setType(SharedImageProvider.MIME)
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                // The clip carries the read grant through the chooser to the app the user picks.
                send.clipData = ClipData.newRawUri(null, uri)
                context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                ShareImageResult.Shared
            }
        }
    }
}

@Composable
actual fun rememberCopyText(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(null, text))
        }
    }
}

/** Writes [bitmap] as the one shared image (each share replaces the last) and returns its content URI. */
internal fun SharedImageProvider.Companion.write(context: Context, bitmap: Bitmap): Uri {
    val file = file(context)
    file.parentFile?.mkdirs()
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return Uri.Builder().scheme("content").authority(authority(context)).appendPath(file.name).build()
}

internal fun SharedImageProvider.Companion.file(context: Context): File = File(File(context.cacheDir, DIRECTORY), FILE_NAME)
