package com.jassycliq.orbit.core.media

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.model.SaveRequest
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.withContext

/** Desktop saves into ~/Pictures/Orbit. Reddit videos keep only their video track here. */
@ContributesBinding(AppScope::class)
internal class DesktopMediaSaver(private val dispatchers: OrbitDispatchers) : MediaSaver {
    override suspend fun save(request: SaveRequest): Unit = withContext(dispatchers.io) {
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
            Unit
        } finally {
            connection.disconnect()
        }
    }
}
