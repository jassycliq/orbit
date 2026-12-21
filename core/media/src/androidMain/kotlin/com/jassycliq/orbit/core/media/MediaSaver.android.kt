package com.jassycliq.orbit.core.media

import android.app.Application
import android.content.ContentValues
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.permissions.Permission
import com.jassycliq.orbit.core.permissions.Permissions
import com.jassycliq.orbit.core.permissions.isGranted
import com.jassycliq.orbit.core.model.MediaLinks
import com.jassycliq.orbit.core.model.SaveKind
import com.jassycliq.orbit.core.model.SaveRequest
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.withContext

/**
 * Saves into MediaStore: Pictures/Orbit and Movies/Orbit on Android 10+, which needs no permission. Android 9
 * has no per-app folders in MediaStore, so files land in Pictures and Movies, after the user allows storage
 * (Permission.SaveToGallery; WRITE_EXTERNAL_STORAGE, declared up to SDK 28 in this module's manifest).
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AndroidMediaSaver(
    private val context: Application,
    private val dispatchers: OrbitDispatchers,
    private val permissions: Permissions,
) : MediaSaver {

    override suspend fun save(request: SaveRequest) {
        if (!permissions.request(Permission.SaveToGallery).isGranted) throw SaveNotAllowedException()
        saveFile(request)
    }

    private suspend fun saveFile(request: SaveRequest) = withContext(dispatchers.io) {
        val dir = File(context.cacheDir, "media-save").apply { mkdirs() }
        val temps = ArrayList<File>()
        fun temp(prefix: String) = File.createTempFile(prefix, ".tmp", dir).also(temps::add)
        try {
            val main = temp("media")
            val mime = download(request.url, main)
            var output = main
            if (request.kind == SaveKind.Video) {
                // v.redd.it keeps the sound in its own file; without it the saved video would be silent.
                val audio = temp("audio")
                val hasAudio = redditAudioCandidates(request.url).any { runCatching { download(it, audio) }.isSuccess }
                if (hasAudio) {
                    val muxed = temp("muxed")
                    if (runCatching { mux(video = main, audio = audio, into = muxed) }.isSuccess) output = muxed
                }
            }
            publish(output, mediaFileName(request.url, request.kind, mime))
        } finally {
            temps.forEach { it.delete() }
        }
    }

    private fun publish(file: File, name: String) {
        val mime = mimeTypeOf(name)
        val isImage = mime.startsWith("image/")
        val scoped = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val collection = when {
            !scoped -> if (isImage) MediaStore.Images.Media.EXTERNAL_CONTENT_URI else MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            isImage -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            if (scoped) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, (if (isImage) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_MOVIES) + "/Orbit")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: throw IOException("Couldn't create $name")
        try {
            val out = resolver.openOutputStream(uri) ?: throw IOException("Couldn't write $name")
            out.use { sink -> file.inputStream().use { it.copyTo(sink) } }
            if (scoped) resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }
}

/** Downloads [url] into [into] and returns the server's content type. */
private fun download(url: String, into: File): String? {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", MediaLinks.MEDIA_USER_AGENT)
        val code = connection.responseCode
        if (code !in 200..299) throw IOException("${hostOf(url)} answered $code")
        connection.inputStream.use { input -> into.outputStream().use { input.copyTo(it) } }
        return connection.contentType
    } finally {
        connection.disconnect()
    }
}

/** Copies the video track of [video] and the audio track of [audio] into one mp4, without re-encoding. */
private fun mux(video: File, audio: File, into: File) {
    val muxer = MediaMuxer(into.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    val sources = listOf(video to "video/", audio to "audio/").map { (file, prefix) ->
        val extractor = MediaExtractor().apply { setDataSource(file.path) }
        val track = (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith(prefix) == true
        } ?: run {
            extractor.release()
            throw IOException("No $prefix track")
        }
        extractor.selectTrack(track)
        extractor to muxer.addTrack(extractor.getTrackFormat(track))
    }
    try {
        muxer.start()
        val buffer = ByteBuffer.allocate(2 * 1024 * 1024)
        val info = MediaCodec.BufferInfo()
        sources.forEach { (extractor, track) ->
            while (true) {
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                val flags = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                info.set(0, size, extractor.sampleTime, flags)
                muxer.writeSampleData(track, buffer, info)
                extractor.advance()
            }
        }
        muxer.stop()
    } finally {
        sources.forEach { it.first.release() }
        muxer.release()
    }
}
