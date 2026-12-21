package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.jassycliq.orbit.core.coroutines.LocalOrbitDispatchers
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Desktop saves into ~/Pictures/Orbit. Reddit videos keep only their video track here. */
@Composable
actual fun rememberMediaSaver(): MediaSaver {
    val io = LocalOrbitDispatchers.current.io
    return remember(io) { desktopSaver(io) }
}

private fun desktopSaver(io: CoroutineDispatcher) = MediaSaver { request ->
    withContext(io) {
        val dir = File(System.getProperty("user.home"), "Pictures/Orbit").apply { mkdirs() }
        val connection = URI(request.url).toURL().openConnection() as HttpURLConnection
        try {
            connection.setRequestProperty("User-Agent", "Orbit") // not-ui-text: HTTP header
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("${hostOf(request.url)} answered $code")
            val name = mediaFileName(request.url, request.kind, connection.contentType)
            val target = generateSequence(0) { it + 1 }
                .map { n -> if (n == 0) File(dir, name) else File(dir, "${name.substringBeforeLast('.')}-$n.${name.substringAfterLast('.')}") }
                .first { !it.exists() }
            connection.inputStream.use { input -> target.outputStream().use { input.copyTo(it) } }
        } finally {
            connection.disconnect()
        }
    }
}
