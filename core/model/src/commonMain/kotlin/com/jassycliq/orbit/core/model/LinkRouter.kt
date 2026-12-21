package com.jassycliq.orbit.core.model

/** Where a tapped link should go: Reddit links open in-app, direct media opens in the viewer. */
sealed interface LinkTarget {
    data class Subreddit(val name: String) : LinkTarget
    data class Post(val postId: String, val commentId: String? = null) : LinkTarget
    data class User(val name: String) : LinkTarget
    data class Image(val url: String) : LinkTarget

    /** A video or GIF file (Imgur gifv, Giphy, a bare mp4): plays in the viewer. */
    data class Video(val url: String, val isGif: Boolean) : LinkTarget

    /** A page that loads in the viewer after a lookup: an Imgur album, RedGIFs or Streamable. */
    data class Hosted(val media: HostedMedia, val url: String) : LinkTarget
    data class External(val url: String) : LinkTarget
}

object LinkRouter {
    private val redditHosts = setOf("reddit.com", "www.reddit.com", "old.reddit.com", "new.reddit.com", "np.reddit.com", "m.reddit.com", "i.reddit.com")
    private val imageExtensions = listOf(".jpg", ".jpeg", ".png", ".webp", ".gif")

    fun route(url: String): LinkTarget {
        val trimmed = url.trim()
        val absolute = when {
            trimmed.startsWith("/") -> "https://www.reddit.com$trimmed"
            trimmed.startsWith("r/") || trimmed.startsWith("u/") -> "https://www.reddit.com/$trimmed"
            else -> trimmed
        }
        val withoutScheme = absolute.substringAfter("://", missingDelimiterValue = "")
        if (withoutScheme.isEmpty()) return LinkTarget.External(absolute)
        val host = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#').lowercase().substringAfter('@')
        val path = withoutScheme.substringAfter('/', "").substringBefore('?').substringBefore('#')
        val segments = path.split('/').filter { it.isNotEmpty() }

        if (host == "i.redd.it" || host == "preview.redd.it" || host == "i.imgur.com" && imageExtensions.any { path.lowercase().endsWith(it) }) {
            return LinkTarget.Image(absolute)
        }
        MediaLinks.hosted(absolute)?.let { return LinkTarget.Hosted(it, absolute) }
        MediaLinks.direct(absolute)?.let { return it }
        if (host == "redd.it" && segments.size == 1) return LinkTarget.Post(segments[0])
        if (host in redditHosts) {
            when {
                segments.size >= 4 && segments[0] == "r" && segments[2] == "comments" ->
                    return LinkTarget.Post(segments[3], segments.getOrNull(5))
                segments.size >= 2 && segments[0] == "comments" ->
                    return LinkTarget.Post(segments[1], segments.getOrNull(3))
                segments.size == 2 && segments[0] == "r" -> return LinkTarget.Subreddit(segments[1])
                segments.size >= 2 && (segments[0] == "u" || segments[0] == "user") -> return LinkTarget.User(segments[1])
            }
        }
        if (imageExtensions.any { path.lowercase().endsWith(it) }) return LinkTarget.Image(absolute)
        return LinkTarget.External(absolute)
    }
}
