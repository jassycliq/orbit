package com.jassycliq.orbit.data.applock

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.jassycliq.orbit.data.platform.PlatformContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/** Orbit's activities as the app lock sees them. */
internal interface ActivityTracker {
    /** True while any of Orbit's activities is started (a rotation's stop-then-start isn't leaving). */
    val visible: StateFlow<Boolean>

    /** The resumed activity, for a prompt that needs one; null between activities. */
    val current: Activity?

    /** Runs [action] on each activity as it's created or resumed, and on the resumed one now. */
    fun onEachActivity(action: (Activity) -> Unit)
}

/**
 * Follows Orbit's activities through the Application's lifecycle callbacks. The graph is built in the first
 * activity's onCreate, before it starts, so counting starts from zero; it reads as visible until a stop anyway.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AndroidActivities(app: PlatformContext) : ActivityTracker {
    private val shown = MutableStateFlow(true)
    override val visible: StateFlow<Boolean> = shown.asStateFlow()

    private var started = 0
    private var resumed = WeakReference<Activity>(null)
    private val actions = mutableListOf<(Activity) -> Unit>()

    override val current: Activity? get() = resumed.get()

    init {
        app.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = actions.forEach { it(activity) }

                override fun onActivityStarted(activity: Activity) {
                    started++
                    shown.value = true
                }

                override fun onActivityResumed(activity: Activity) {
                    resumed = WeakReference(activity)
                    actions.forEach { it(activity) }
                }

                override fun onActivityPaused(activity: Activity) {
                    if (resumed.get() === activity) resumed = WeakReference(null)
                }

                override fun onActivityStopped(activity: Activity) {
                    started = (started - 1).coerceAtLeast(0)
                    if (started == 0 && !activity.isChangingConfigurations) shown.value = false
                }

                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }

    override fun onEachActivity(action: (Activity) -> Unit) {
        actions += action
        current?.let { activity -> activity.runOnUiThread { action(activity) } }
    }
}
