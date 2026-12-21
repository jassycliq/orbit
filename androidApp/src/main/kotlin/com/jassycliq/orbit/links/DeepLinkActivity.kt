package com.jassycliq.orbit.links

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import com.jassycliq.orbit.OrbitApplication
import com.slack.circuit.runtime.screen.Screen

/**
 * Opens Reddit links from other apps in their own task, separate from the launcher's.
 *
 * - The manifest gives it its own `taskAffinity` and `singleTask`, so a link never lands on top of the
 *   user's normal Orbit session, and launching Orbit from the home screen never resumes the link's task.
 * - The linked screen is the root of the nav stack. Back walks through whatever the user opened from it,
 *   and back on the root finishes this activity, which returns to the app the link came from.
 * - `autoRemoveFromRecents` drops the task from Recents once it finishes; until then it sits there as its
 *   own card that Recents can bring back.
 * - A second link while the task is alive replaces its stack with the new link.
 */
class DeepLinkActivity : ComponentActivity() {
    private var root by mutableStateOf<Screen?>(null)

    /** Bumped for every new link so the nav stack starts over even when the same link is opened again. */
    private var generation by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Bar icons start from the system's dark mode; OrbitTheme's SystemBarIcons switches them to the app
        // theme's before the first frame.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        generation = savedInstanceState?.getInt(KEY_GENERATION) ?: 0
        if (!route(intent)) return
        // Built before the first frame, as in MainActivity, so the app lock sees this activity start.
        val app = (application as OrbitApplication).graph.app
        setContent {
            CompositionLocalProvider(LocalUriHandler provides ExternalUriHandler(this)) {
                val current = root ?: return@CompositionLocalProvider
                // A new key means a fresh saveable nav stack; the same key restores it after rotation or
                // process death.
                key(generation, block = { app(root = current, onRootPop = ::finish) })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        generation++
        route(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_GENERATION, generation)
    }

    /** Points [root] at the intent's link; links Orbit can't show go to the browser. False when finishing. */
    private fun route(intent: Intent): Boolean {
        val url = intent.dataString
        val screen = url?.let((application as OrbitApplication).graph.deepLinks::screenFor)
        if (screen == null) {
            if (url != null) runCatching { ExternalUriHandler.openOutsideApp(this, url) }
            if (root == null) {
                finish()
                return false
            }
            return true
        }
        root = screen
        return true
    }

    private companion object {
        const val KEY_GENERATION = "deep_link_generation"
    }
}
