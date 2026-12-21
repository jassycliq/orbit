package com.jassycliq.orbit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import com.jassycliq.orbit.links.ExternalUriHandler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val graph = (application as OrbitApplication).graph
        setContent {
            CompositionLocalProvider(LocalUriHandler provides ExternalUriHandler(this)) {
                OrbitApp(graph)
            }
        }
    }
}
