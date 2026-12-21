package com.jassycliq.orbit.links

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.ui.platform.UriHandler

/**
 * Opens links outside Orbit. Once Orbit handles reddit.com links, a plain VIEW intent for a Reddit URL
 * ("Open in browser", a wiki page) would come straight back into Orbit, so those go to the browser
 * instead. Everything else (YouTube, Twitter...) still goes to whichever app the user picked.
 */
class ExternalUriHandler(private val activity: Activity) : UriHandler {
    override fun openUri(uri: String) {
        openOutsideApp(activity, uri)
    }

    companion object {
        fun openOutsideApp(activity: Activity, uri: String) {
            val view = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
            val handler = activity.packageManager.resolveActivity(view, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
            if (handler?.packageName != activity.packageName) {
                activity.startActivity(view)
                return
            }
            val inBrowser = Intent(view).apply {
                selector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
            }
            try {
                activity.startActivity(inBrowser)
            } catch (_: ActivityNotFoundException) {
                // No app claims the browser category: offer every handler except Orbit itself.
                val chooser = Intent.createChooser(view, null).putExtra(
                    Intent.EXTRA_EXCLUDE_COMPONENTS,
                    arrayOf(ComponentName(activity, DeepLinkActivity::class.java)),
                )
                activity.startActivity(chooser)
            }
        }
    }
}
