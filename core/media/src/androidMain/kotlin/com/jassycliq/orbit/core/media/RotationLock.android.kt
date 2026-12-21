package com.jassycliq.orbit.core.media

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun SmartRotationLock(enabled: Boolean) {
    val activity = LocalContext.current.findActivity() ?: return
    // Phones only: tablets and unfolded foldables keep their adaptive layouts in every orientation.
    val isPhone = LocalConfiguration.current.smallestScreenWidthDp < TABLET_SMALLEST_WIDTH_DP
    val policy = rotationPolicy(enabled, isPhone, LocalRotationRequests.current.count > 0)
    LaunchedEffect(activity, policy) {
        activity.requestedOrientation = when (policy) {
            RotationPolicy.System -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            RotationPolicy.Portrait -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            // Follows the sensor, but still honors the system's own rotation lock.
            RotationPolicy.Sensor -> ActivityInfo.SCREEN_ORIENTATION_FULL_USER
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val TABLET_SMALLEST_WIDTH_DP = 600
