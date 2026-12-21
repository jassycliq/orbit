package com.jassycliq.orbit.core.designsystem.components

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns

/**
 * Serves the Share as Image PNG to the app the user shares it with, read-only and only through the
 * per-share URI grant (the provider isn't exported). A tiny FileProvider without its XML path config, so
 * the design system needs no Android resources for it.
 */
class SharedImageProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String = MIME

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val context = requireNotNull(context)
        require(uri.lastPathSegment == FILE_NAME) { "Unknown file" }
        return ParcelFileDescriptor.open(file(context), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val file = file(requireNotNull(context))
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        return MatrixCursor(columns, 1).apply {
            addRow(columns.map { if (it == OpenableColumns.SIZE) file.length() else FILE_NAME })
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    companion object {
        const val MIME = "image/png"
        internal const val DIRECTORY = "shared-images"
        internal const val FILE_NAME = "orbit-share.png"

        /** Matches the authority in this module's AndroidManifest.xml. */
        internal fun authority(context: Context): String = "${context.packageName}.orbit.sharedimages"
    }
}
