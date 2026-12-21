package com.jassycliq.orbit.data.applock

import android.app.Activity
import android.os.Build
import com.jassycliq.orbit.data.platform.ActivityTracker
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.StateFlow

/** Orbit's visibility from its activities, and its Recents preview on each of them. */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AndroidAppWindows(private val activities: ActivityTracker) : AppWindows {
    override val visible: StateFlow<Boolean> get() = activities.visible

    @Volatile
    private var hide = false

    init {
        activities.onEachActivity(::apply)
    }

    override fun hidePreviews(hide: Boolean) {
        this.hide = hide
        activities.current?.let { activity -> activity.runOnUiThread { apply(activity) } }
    }

    /**
     * Android 13+ leaves Orbit's Recents card blank without blocking screenshots. Older versions only offer
     * FLAG_SECURE, which also blocks screenshots and screen sharing, so they keep the preview.
     */
    private fun apply(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) activity.setRecentsScreenshotEnabled(!hide)
    }
}
