package com.jassycliq.orbit.core.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.jassycliq.orbit.core.coroutines.LocalOrbitDispatchers
import com.jassycliq.orbit.core.model.MediaLinks
import com.jassycliq.orbit.core.model.SaveKind
import com.jassycliq.orbit.core.model.SaveRequest
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Composable
actual fun rememberMediaSaver(): MediaSaver {
    val context = LocalContext.current.applicationContext
    val io = LocalOrbitDispatchers.current.io
    return remember(context, io) { AndroidMediaSaver(context, io) }
}

/** Saves into MediaStore (Pictures/Orbit, Movies/Orbit), which needs no storage permission on Android 10+. */
private class AndroidMediaSaver(private val context: Context, private val io: CoroutineDispatcher) : MediaSaver {

    override suspend fun save(request: SaveRequest) = withContext(io) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) throw IOException("Saving media needs Android 10 or newer")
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

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun publish(file: File, name: String) {
        val mime = mimeTypeOf(name)
        val isImage = mime.startsWith("image/")
        val collection = if (isImage) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, (if (isImage) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_MOVIES) + "/Orbit")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: throw IOException("Couldn't create $name")
        try {
            val out = resolver.openOutputStream(uri) ?: throw IOException("Couldn't write $name")
            out.use { sink -> file.inputStream().use { it.copyTo(sink) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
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
