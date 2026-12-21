package com.jassycliq.orbit.core.model

/** Media hosts whose pages need a lookup before the viewer can show them. */
enum class MediaHost { ImgurAlbum, RedGifs, Streamable }

/** A page on a [MediaHost], e.g. a RedGIFs watch page, by its id there. */
data class HostedMedia(val host: MediaHost, val id: String)

/**
 * Recognizes the media links Apollo handled natively, so they open in the viewer instead of the browser:
 * pages that need a lookup ([hosted]: Imgur albums, RedGIFs, Streamable), links that map straight to a
 * file ([direct]: Imgur pages and gifv, Giphy, bare mp4s), and YouTube videos (handed to the YouTube app).
 */
object MediaLinks {
    /** Sent with media requests and by the player: RedGIFs signs its links for the requesting user agent. */
    const val MEDIA_USER_AGENT = "Orbit"

    private val imgurHosts = setOf("imgur.com", "www.imgur.com", "m.imgur.com")
    private val redGifsHosts = setOf("redgifs.com", "www.redgifs.com", "v3.redgifs.com", "i.redgifs.com")
    private val streamableHosts = setOf("streamable.com", "www.streamable.com")
    private val giphyHosts = setOf("giphy.com", "www.giphy.com", "i.giphy.com", "media.giphy.com", "media0.giphy.com", "media1.giphy.com", "media2.giphy.com", "media3.giphy.com", "media4.giphy.com")
    private val youTubeHosts = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtube-nocookie.com", "www.youtube-nocookie.com")
    private val imgurId = Regex("[A-Za-z0-9]{5,10}")
    private val imgurReserved = setOf("a", "gallery", "t", "r", "user", "upload", "signin", "register", "search", "hot", "new", "top")
    private val redGifsId = Regex("[a-z]+")
    private val streamableId = Regex("[a-z0-9]{4,12}")
    private val giphyId = Regex("[A-Za-z0-9]{6,40}")
    private val youTubeId = Regex("[A-Za-z0-9_-]{11}")

    /**
     * Whether [url] is an animated image file: a `.gif` path, or a server-reported `image/gif`
     * [contentType]. Hosts that transcode GIFs to mp4 (Reddit, Imgur gifv, Giphy) never get here.
     */
    fun isAnimatedImage(url: String, contentType: String? = null): Boolean =
        contentType?.substringBefore(';')?.trim()?.equals("image/gif", ignoreCase = true) == true ||
            url.substringBefore('#').substringBefore('?').endsWith(".gif", ignoreCase = true)

    /** The host page behind [url] when it needs a lookup (album, RedGIFs, Streamable), or null. */
    fun hosted(url: String): HostedMedia? {
        val (host, segments) = parts(url) ?: return null
        return when (host) {
            in imgurHosts -> imgurAlbumId(segments)?.let { HostedMedia(MediaHost.ImgurAlbum, it) }
            in redGifsHosts -> redGifsId(host, segments)?.let { HostedMedia(MediaHost.RedGifs, it) }
            in streamableHosts -> streamableId(segments)?.let { HostedMedia(MediaHost.Streamable, it) }
            else -> null
        }
    }

    /**
     * Where [url] plays or shows directly, without a lookup: Imgur gifv/mp4 and single-image pages, Giphy,
     * and bare mp4 links. Null for anything else (including plain images, which [LinkRouter] handles).
     */
    fun direct(url: String): LinkTarget? {
        val (host, segments) = parts(url) ?: return null
        val last = segments.lastOrNull() ?: return null
        val extension = last.substringAfterLast('.', "").lowercase()
        val stem = last.substringBeforeLast('.')
        return when {
            host == "i.imgur.com" && (extension == "gifv" || extension == "mp4") && imgurId.matches(stem) ->
                LinkTarget.Video("https://i.imgur.com/$stem.mp4", isGif = true)
            // imgur.com/<id> is a single image's page; i.imgur.com serves the file under any extension.
            host in imgurHosts && segments.size == 1 && last !in imgurReserved && imgurId.matches(stem) ->
                LinkTarget.Image("https://i.imgur.com/$stem.jpg")
            host in giphyHosts -> giphyId(host, segments)?.let { LinkTarget.Video("https://media.giphy.com/media/$it/giphy.mp4", isGif = true) }
            extension == "mp4" -> LinkTarget.Video(url.trim(), isGif = false)
            else -> null
        }
    }

    /** The album id of an Imgur album or gallery page, or null. */
    fun imgurAlbumId(url: String): String? = parts(url)?.takeIf { it.host in imgurHosts }?.let { imgurAlbumId(it.segments) }

    /** The video id of a YouTube watch, short, live, embed or youtu.be link, or null. */
    fun youTubeVideoId(url: String): String? {
        val (host, segments, query) = parts(url) ?: return null
        val id = when {
            host == "youtu.be" -> segments.firstOrNull()
            host in youTubeHosts -> when (segments.firstOrNull()) {
                "watch" -> queryParam(query, "v")
                "shorts", "live", "embed", "v" -> segments.getOrNull(1)
                else -> null
            }
            else -> null
        }
        return id?.takeIf { youTubeId.matches(it) }
    }

    fun isYouTube(url: String): Boolean = youTubeVideoId(url) != null

    /**
     * `imgur.com/a/<id>`, `/gallery/<id>`, `/t/<tag>/<id>`. New-style links append the id to a title slug
     * (`/a/some-title-AbC12dE`), so the id is what follows the last dash.
     */
    private fun imgurAlbumId(segments: List<String>): String? {
        val slug = when {
            segments.size >= 2 && (segments[0] == "a" || segments[0] == "gallery") -> segments[1]
            segments.size >= 3 && segments[0] == "t" -> segments[2]
            else -> return null
        }
        return slug.substringAfterLast('-').takeIf { imgurId.matches(it) }
    }

    /** `redgifs.com/watch/<id>`, `/ifr/<id>`, `i.redgifs.com/i/<id>.jpg`. Ids are lowercase words. */
    private fun redGifsId(host: String, segments: List<String>): String? {
        val raw = when {
            host == "i.redgifs.com" && segments.size == 2 && segments[0] == "i" -> segments[1].substringBefore('.')
            segments.size >= 2 && (segments[0] == "watch" || segments[0] == "ifr") -> segments[1]
            else -> return null
        }
        return raw.substringBefore('-').lowercase().takeIf { redGifsId.matches(it) }
    }

    /** `streamable.com/<code>`, `/e/<code>`, `/o/<code>`. */
    private fun streamableId(segments: List<String>): String? {
        val raw = when {
            segments.size == 1 -> segments[0]
            segments.size == 2 && (segments[0] == "e" || segments[0] == "o") -> segments[1]
            else -> return null
        }
        return raw.lowercase().takeIf { streamableId.matches(it) }
    }

    /** `giphy.com/gifs/<slug>-<id>`, `media.giphy.com/media/<id>/giphy.gif`, `i.giphy.com/<id>.gif`. */
    private fun giphyId(host: String, segments: List<String>): String? {
        val raw = when {
            host == "i.giphy.com" && segments.size == 1 -> segments[0].substringBefore('.')
            host == "i.giphy.com" && segments.size >= 2 && segments[0] == "media" -> segments[1]
            host.startsWith("media") && segments.size >= 2 && segments[0] == "media" -> segments[1]
            segments.size >= 2 && (segments[0] == "gifs" || segments[0] == "embed") -> segments[1].substringAfterLast('-')
            else -> return null
        }
        return raw.takeIf { giphyId.matches(it) }
    }

    private data class Parts(val host: String, val segments: List<String>, val query: String)

    private fun parts(url: String): Parts? {
        val withoutScheme = url.trim().substringAfter("://", missingDelimiterValue = "")
        if (withoutScheme.isEmpty()) return null
        val authority = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = authority.substringAfter('@').substringBefore(':').lowercase()
        val rest = withoutScheme.drop(authority.length)
        val path = rest.substringBefore('?').substringBefore('#')
        val query = if ('?' in rest) rest.substringAfter('?').substringBefore('#') else ""
        return Parts(host, path.split('/').filter { it.isNotEmpty() }, query)
    }

    private fun queryParam(query: String, name: String): String? =
        query.split('&').firstOrNull { it.substringBefore('=') == name }?.substringAfter('=', "")?.takeIf { it.isNotEmpty() }
}
