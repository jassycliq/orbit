package com.jassycliq.orbit.core.designsystem.theme

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap

/**
 * Re-runs the platform's [enableEdgeToEdge] with the winning request's dark flag, instead of its default of
 * reading the system's dark mode, which is wrong whenever Orbit's theme setting differs from the system's.
 * The bars stay transparent; the navigation bar keeps the platform's contrast scrim where it needs one.
 */
@Composable
actual fun SystemBarIcons(onDarkBackground: Boolean) {
    val view = LocalView.current
    val stack = remember(view) { view.context.findComponentActivity()?.let(SystemBarRequests::of) } ?: return
    val request = remember(stack) { SystemBarRequest() }
    SideEffect {
        request.onDarkBackground = onDarkBackground
        stack.push(request)
    }
    DisposableEffect(stack, request) { onDispose { stack.remove(request) } }
}

private class SystemBarRequest {
    var onDarkBackground = false
}

/** The requests made in one activity, oldest first. Touched on the main thread only (composition effects). */
private class SystemBarRequests(private val activity: ComponentActivity) {
    private val requests = mutableListOf<SystemBarRequest>()
    private var applied: Boolean? = null

    /** Adds [request] on top, or keeps its place when it's already there, then applies the winner. */
    fun push(request: SystemBarRequest) {
        if (request !in requests) requests += request
        apply()
    }

    fun remove(request: SystemBarRequest) {
        requests -= request
        apply()
    }

    private fun apply() {
        val dark = requests.lastOrNull()?.onDarkBackground ?: return
        if (dark == applied) return
        applied = dark
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT, detectDarkMode = { dark }),
            navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM, detectDarkMode = { dark }),
        )
    }

    companion object {
        // The scrims enableEdgeToEdge() uses by default (only drawn behind 3-button navigation on Android 9).
        private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

        private val byActivity = WeakHashMap<ComponentActivity, SystemBarRequests>()

        fun of(activity: ComponentActivity): SystemBarRequests = byActivity.getOrPut(activity) { SystemBarRequests(activity) }
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}
