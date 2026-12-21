package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** How a Share as Image hand-off ended. */
enum class ShareImageResult {
    /** The system share sheet opened (Android). */
    Shared,

    /** The image went to the clipboard instead (desktop). */
    Copied,
    Failed,
}

/**
 * Returns a function that shares a PNG of an image: the system share sheet on Android (the file stays in
 * the app's cache, served through a read-only provider), the clipboard on desktop.
 */
@Composable
expect fun rememberShareImage(): suspend (ImageBitmap) -> ShareImageResult

/** Returns a function that puts plain text on the clipboard. */
@Composable
expect fun rememberCopyText(): (String) -> Unit
