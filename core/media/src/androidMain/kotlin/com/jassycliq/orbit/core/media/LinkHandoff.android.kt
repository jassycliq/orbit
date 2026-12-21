package com.jassycliq.orbit.core.media

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.UriHandler
import com.jassycliq.orbit.core.model.MediaLinks

@Composable
actual fun rememberLinkHandoff(openYouTubeInApp: Boolean, fallback: UriHandler): UriHandler {
    val context = LocalContext.current
    return remember(context, openYouTubeInApp, fallback) {
        object : UriHandler {
            override fun openUri(uri: String) {
                if (MediaLinks.isYouTube(uri) && openYouTube(context, uri, openYouTubeInApp)) return
                fallback.openUri(uri)
            }
        }
    }
}

/** Starts the YouTube app (or, when [inApp] is off, a browser) for [uri]; false when nothing can take it. */
private fun openYouTube(context: Context, uri: String, inApp: Boolean): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addCategory(Intent.CATEGORY_BROWSABLE)
    if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    when {
        // Any app that plays YouTube links (YouTube, a YouTube fork, NewPipe), but never a browser.
        inApp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> intent.addFlags(Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER)
        inApp -> intent.setPackage(YOUTUBE_PACKAGE)
        // A host-less web link matches browsers but not the YouTube app, so the browser gets the video.
        else -> intent.selector = Intent(Intent.ACTION_VIEW, Uri.parse("https://")).addCategory(Intent.CATEGORY_BROWSABLE)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private const val YOUTUBE_PACKAGE = "com.google.android.youtube"
