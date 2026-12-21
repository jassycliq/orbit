package com.jassycliq.orbit

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.jassycliq.orbit.data.auth.OAuthLaunchResult
import com.jassycliq.orbit.data.auth.OAuthLauncher
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.orbit_app_icon
import com.jassycliq.orbit.data.platform.PlatformContext
import com.jassycliq.orbit.di.createAppGraph
import org.jetbrains.compose.resources.painterResource
import java.awt.Desktop
import java.net.URI

/**
 * Desktop entry point, mainly for Compose Hot Reload (`./gradlew :desktopApp:hotRun`): the same
 * commonMain UI as Android. Sign-in opens the system browser; the user pastes the redirect URL back.
 */
fun main() {
    val launcher = OAuthLauncher { request ->
        if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI(request.url))
        OAuthLaunchResult.OpenedExternally
    }
    val graph = createAppGraph(PlatformContext(), launcher)
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Orbit",
            icon = painterResource(DsRes.drawable.orbit_app_icon),
            state = rememberWindowState(width = 1100.dp, height = 800.dp),
            content = { graph.app() },
        )
    }
}
