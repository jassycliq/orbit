package com.jassycliq.orbit.feature.settings

import android.content.Context
import android.content.Intent
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Android 12+ only opens unverified web links in an app the user approved in "Open by default", and
 * reddit.com will never verify Orbit. Older versions ask which app to use, so there's nothing to set.
 */
@Composable
actual fun rememberLinkHandling(): LinkHandling? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val context = LocalContext.current
    var state by remember { mutableStateOf(readLinkHandling(context)) }
    // The user changes this in system settings, so re-read it every time they come back.
    LifecycleResumeEffect(context) {
        state = readLinkHandling(context)
        onPauseOrDispose { }
    }
    return state
}

@RequiresApi(Build.VERSION_CODES.S)
private fun readLinkHandling(context: Context): LinkHandling? {
    val manager = context.getSystemService(DomainVerificationManager::class.java) ?: return null
    val hosts = runCatching { manager.getDomainVerificationUserState(context.packageName) }.getOrNull()
        ?.hostToStateMap ?: return null
    val enabled = hosts.values.count { it != DomainVerificationUserState.DOMAIN_STATE_NONE }
    return LinkHandling(enabledHosts = enabled, totalHosts = hosts.size) {
        val intent = Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
