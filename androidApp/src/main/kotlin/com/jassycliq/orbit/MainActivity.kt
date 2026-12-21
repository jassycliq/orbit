package com.jassycliq.orbit

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.jassycliq.orbit.links.ExternalUriHandler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        // Light icons over the splash's dark backdrop (Android 9-11 draw it in this window). OrbitTheme's
        // SystemBarIcons switches them to the app theme's before the first app frame.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Built here rather than on the first frame so app-wide watchers (the app lock's activity tracking) see
        // this activity start and resume.
        val app = (application as OrbitApplication).graph.app
        setContent(content = { CompositionLocalProvider(LocalUriHandler provides ExternalUriHandler(this), content = { app() }) })
    }
}
