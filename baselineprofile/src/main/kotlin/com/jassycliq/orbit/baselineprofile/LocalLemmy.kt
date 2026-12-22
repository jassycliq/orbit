package com.jassycliq.orbit.baselineprofile

import android.content.res.AssetManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.Closeable
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.Executors

/**
 * A Lemmy server on the device, so every run scrolls the same feed: videos with and without a poster, pictures and
 * text posts, [PAGE_SIZE] a page without end. A public server made the journeys depend on its content and on the
 * network, and a feed that didn't load went unnoticed (the first committed profiles had no post row in them).
 * Every post has media addresses of its own, so nothing comes from a cache the first time it's shown.
 */
internal class LocalLemmy(private val assets: AssetManager) : Closeable {
    // Reuses the address: the last test's connections can still be closing, and would refuse it.
    private val socket = ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress(HOST, PORT))
    }
    private val workers = Executors.newCachedThreadPool()
    private val clip by lazy { assets.open("clip.mp4").use { it.readBytes() } }
    private val picture by lazy { assets.open("picture.jpg").use { it.readBytes() } }

    init {
        workers.execute {
            while (!socket.isClosed) {
                val client = try {
                    socket.accept()
                } catch (_: SocketException) {
                    break
                }
                workers.execute { client.use(::answer) }
            }
        }
    }

    override fun close() {
        socket.close()
        workers.shutdownNow()
    }

    private fun answer(client: Socket) {
        try {
            val lines = client.getInputStream().bufferedReader()
            val target = lines.readLine()?.split(' ')?.getOrNull(1) ?: return
            val headers = generateSequence { lines.readLine()?.takeIf { it.isNotEmpty() } }.toList()
            val range = headers.firstOrNull { it.startsWith("Range:", ignoreCase = true) }?.substringAfter("bytes=")
            val out = client.getOutputStream()
            val path = target.substringBefore('?')
            when {
                path.endsWith("/post/list") -> out.send(postPage(target).toString().toByteArray(), "application/json")
                path.endsWith("/comment/list") -> out.send(comments().toString().toByteArray(), "application/json")
                path.endsWith("/post") -> out.send(JSONObject().put("post_view", postView(queryInt(target, "id", 0))).toString().toByteArray(), "application/json")
                path.startsWith("/api/") -> out.send("{}".toByteArray(), "application/json")
                path.endsWith(".mp4") -> out.send(clip, "video/mp4", range)
                path.endsWith(".jpg") -> out.send(picture, "image/jpeg")
                else -> out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
            }
            out.flush()
        } catch (_: SocketException) {
            // The app stopped listening: a row scrolled away before its media arrived.
        }
    }

    private fun OutputStream.send(body: ByteArray, type: String, range: String? = null) {
        val start = range?.substringBefore('-')?.toIntOrNull()?.coerceAtMost(body.size) ?: 0
        val end = range?.substringAfter('-')?.toIntOrNull()?.plus(1)?.coerceIn(start, body.size) ?: body.size
        val status = if (range == null) "200 OK" else "206 Partial Content"
        val contentRange = if (range == null) "" else "Content-Range: bytes $start-${end - 1}/${body.size}\r\n"
        write("HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: ${end - start}\r\nAccept-Ranges: bytes\r\n${contentRange}Connection: close\r\n\r\n".toByteArray())
        write(body, start, end - start)
    }

    private fun postPage(target: String): JSONObject {
        val first = (queryInt(target, "page", 1) - 1) * PAGE_SIZE
        return JSONObject().put("posts", JSONArray((first until first + PAGE_SIZE).map(::postView)))
    }

    private fun postView(id: Int): JSONObject {
        val post = JSONObject()
            .put("id", id)
            .put("name", "$TITLE $id with a title long enough to wrap on to a second line on a phone")
            .put("published", "2026-01-01T00:00:00Z")
        when (id % 4) {
            0 -> post.put("url", "$URL/video/$id.mp4").put("thumbnail_url", "$URL/poster/$id.jpg")
            1 -> post.put("url", "$URL/picture/$id.jpg").put("thumbnail_url", "$URL/thumb/$id.jpg")
            2 -> post.put("url", "$URL/video/$id.mp4")
            else -> post.put("body", BODY)
        }
        return JSONObject()
            .put("post", post)
            .put("creator", person())
            .put("community", JSONObject().put("name", "benchmarks").put("actor_id", "$URL/c/benchmarks"))
            .put("counts", counts().put("comments", COMMENTS))
    }

    private fun comments() = JSONObject().put(
        "comments",
        JSONArray(
            (1..COMMENTS).map { id ->
                JSONObject()
                    .put("comment", JSONObject().put("id", id).put("content", BODY).put("published", "2026-01-01T00:00:00Z").put("path", if (id % 3 == 1) "0.$id" else "0.${id - 1}.$id"))
                    .put("creator", person())
                    .put("counts", counts())
            },
        ),
    )

    private fun person() = JSONObject().put("name", "someone").put("actor_id", "$URL/u/someone")
    private fun counts() = JSONObject().put("score", 1234).put("upvotes", 1300).put("downvotes", 66)
    private fun queryInt(target: String, name: String, default: Int) = Regex("[?&]$name=(\\d+)").find(target)?.groupValues?.get(1)?.toInt() ?: default

    companion object {
        private const val HOST = "127.0.0.1"
        private const val PORT = 8536
        private const val PAGE_SIZE = 25
        private const val COMMENTS = 40
        private const val BODY = "A few sentences of text, so rows without media have something to measure. " +
            "It runs on for a while, past the three lines a feed row shows, and then it stops."
        const val URL = "http://$HOST:$PORT"

        /** Every post's title starts with this. */
        const val TITLE = "Post number"
    }
}
