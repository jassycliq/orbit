package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Apollo's Smart Rotation Lock. Call once at the app root: while [enabled], a phone-sized window stays in
 * portrait, except while a screen that called [AllowRotation] (the media viewer) is showing, which follows
 * the device into landscape. Tablets and foldables are never locked.
 */
@Composable
expect fun SmartRotationLock(enabled: Boolean)

/** Lets the device rotate while this is in the composition, even under [SmartRotationLock]. */
@Composable
fun AllowRotation() {
    DisposableEffect(Unit) {
        RotationRequests.count++
        onDispose { RotationRequests.count-- }
    }
}

internal object RotationRequests {
    var count by mutableIntStateOf(0)
}

/** What [SmartRotationLock] asks of the window. */
enum class RotationPolicy { System, Portrait, Sensor }

/** Portrait on phones while the lock is on and nothing asked to rotate; a rotation request follows the device. */
fun rotationPolicy(enabled: Boolean, isPhone: Boolean, rotationRequested: Boolean): RotationPolicy = when {
    !enabled || !isPhone -> RotationPolicy.System
    rotationRequested -> RotationPolicy.Sensor
    else -> RotationPolicy.Portrait
}
