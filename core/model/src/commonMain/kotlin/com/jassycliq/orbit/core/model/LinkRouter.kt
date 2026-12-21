package com.jassycliq.orbit.core.model

/** Where a tapped or deep-linked URL should go: Reddit links open in-app, direct media opens in the viewer. */
sealed interface LinkTarget {
    data class Subreddit(val name: String) : LinkTarget

    /** A post, or with [commentId] a comment permalink; [context] is the `?context=` parent count, if given. */
    data class Post(val postId: String, val commentId: String? = null, val context: Int? = null) : LinkTarget
    data class User(val name: String) : LinkTarget
    data class Image(val url: String) : LinkTarget

    /** A video or GIF file (Imgur gifv, Giphy, a bare mp4): plays in the viewer. */
    data class Video(val url: String, val isGif: Boolean) : LinkTarget

    /** A page that loads in the viewer after a lookup: an Imgur album, RedGIFs or Streamable. */
    data class Hosted(val media: HostedMedia, val url: String) : LinkTarget

    /**
     * Reddit's app share links (`/r/<sub>/s/<id>`, `/s/<id>`), `reddit.app.link` short links and
     * `v.redd.it/<id>` video links. They hide the post behind a redirect, so they have to be resolved over
     * the network before they can be routed.
     */
    data class ShareLink(val url: String) : LinkTarget
    data class External(val url: String) : LinkTarget
}

object LinkRouter {
    private val redditHosts = setOf("reddit.com", "www.reddit.com", "old.reddit.com", "new.reddit.com", "np.reddit.com", "m.reddit.com", "i.reddit.com", "sh.reddit.com")
    private val imageExtensions = listOf(".jpg", ".jpeg", ".png", ".webp", ".gif")

    /** Subreddit paths that are still just the subreddit's feed (`/r/pics/top`). */
    private val feedSuffixes = setOf("hot", "new", "top", "rising", "controversial", "best")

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
        val query = withoutScheme.substringAfter('?', "").substringBefore('#')
        val segments = path.split('/').filter { it.isNotEmpty() }

        if (host == "i.redd.it" || host == "preview.redd.it" || host == "i.imgur.com" && imageExtensions.any { path.lowercase().endsWith(it) }) {
            return LinkTarget.Image(absolute)
        }
        MediaLinks.hosted(absolute)?.let { return LinkTarget.Hosted(it, absolute) }
        MediaLinks.direct(absolute)?.let { return it }
        if (host == "redd.it" && segments.size == 1) return LinkTarget.Post(segments[0])
        if (host == "reddit.app.link" && segments.isNotEmpty()) return LinkTarget.ShareLink(absolute)
        // v.redd.it/<id> redirects to the post the video belongs to, which plays it at the top.
        if (host == "v.redd.it" && segments.size == 1) return LinkTarget.ShareLink(absolute)
        if (host in redditHosts) redditPath(absolute, segments, query)?.let { return it }
        if (imageExtensions.any { path.lowercase().endsWith(it) }) return LinkTarget.Image(absolute)
        return LinkTarget.External(absolute)
    }

    private fun redditPath(absolute: String, segments: List<String>, query: String): LinkTarget? {
        // Permalinks: /r/<sub>/comments/<id>/<slug>/<comment>, /user/<name>/comments/..., /comments/<id>/...
        val comments = segments.indexOf("comments")
        if (comments >= 0 && comments + 1 < segments.size) {
            val commentId = segments.getOrNull(comments + 3)
            return LinkTarget.Post(segments[comments + 1], commentId, if (commentId != null) contextParam(query) else null)
        }
        if (segments.size >= 2 && segments[0] == "gallery") return LinkTarget.Post(segments[1])
        if (segments.size == 2 && segments[0] == "s") return LinkTarget.ShareLink(absolute)
        if (segments.size >= 4 && segments[0] == "r" && segments[2] == "s") return LinkTarget.ShareLink(absolute)
        if (segments.size >= 2 && segments[0] == "r") {
            if (segments.size == 2 || segments.size == 3 && segments[2].lowercase() in feedSuffixes) return LinkTarget.Subreddit(segments[1])
        }
        if (segments.size >= 2 && (segments[0] == "u" || segments[0] == "user")) return LinkTarget.User(segments[1])
        return null
    }

    private fun contextParam(query: String): Int? = query.split('&')
        .firstOrNull { it.startsWith("context=") }
        ?.substringAfter('=')
        ?.toIntOrNull()
        ?.coerceIn(0, 8)
}
