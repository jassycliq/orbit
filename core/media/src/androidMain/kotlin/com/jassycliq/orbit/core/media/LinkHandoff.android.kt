package com.jassycliq.orbit.core.media

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.UriHandler
import com.jassycliq.orbit.core.model.MediaLinks

@Composable
actual fun rememberLinkHandoff(
    openYouTubeInApp: Boolean,
    inAppBrowser: Boolean,
    fallback: UriHandler,
    onInAppBrowser: () -> Unit,
): UriHandler {
    val context = LocalContext.current
    val toolbar = MaterialTheme.colorScheme.surface.toArgb()
    val beforeTab by rememberUpdatedState(onInAppBrowser)
    return remember(context, openYouTubeInApp, inAppBrowser, fallback, toolbar) {
        object : UriHandler {
            override fun openUri(uri: String) {
                val youTube = MediaLinks.isYouTube(uri)
                // A YouTube link meant for the browser takes the in-app tab like any other link.
                if (youTube && (openYouTubeInApp || !inAppBrowser) && openYouTube(context, uri, openYouTubeInApp)) return
                if (inAppBrowser && openInTab(context, uri, toolbar, beforeTab)) return
                fallback.openUri(uri)
            }
        }
    }
}

/**
 * Opens a web [uri] in a Custom Tab of the browser that provides them (the default browser when it does), so a
 * reddit.com link stays in the browser rather than coming back to Orbit. False for other schemes or when no
 * browser offers Custom Tabs.
 */
private fun openInTab(context: Context, uri: String, toolbarColor: Int, beforeOpen: () -> Unit): Boolean {
    val parsed = Uri.parse(uri)
    if (parsed.scheme != "http" && parsed.scheme != "https") return false
    val browser = CustomTabsClient.getPackageName(context, null) ?: return false
    val tab = CustomTabsIntent.Builder()
        .setDefaultColorSchemeParams(CustomTabColorSchemeParams.Builder().setToolbarColor(toolbarColor).build())
        .setShowTitle(true)
        .setShareState(CustomTabsIntent.SHARE_STATE_ON)
        .build()
    tab.intent.setPackage(browser)
    if (context !is Activity) tab.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    beforeOpen()
    return try {
        tab.launchUrl(context, parsed)
        true
    } catch (_: ActivityNotFoundException) {
        false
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
