package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.LinkRouter
import com.jassycliq.orbit.core.model.LinkTarget
import kotlinx.serialization.json.JsonObject

/**
 * Lemmy's web links (lemmy-ui paths) as Orbit destinations. On the instance the app talks to, `/post/<id>`,
 * `/post/<id>/<comment>`, `/c/<name>` and `/u/<name>` open in Orbit directly, as does PieFed's
 * `/c/<name>/p/<id>/<slug>` post link. The same shapes on any other
 * host are federated copies whose ids differ here, so they come back as [LinkTarget.ShareLink] for a lookup
 * on this instance ([resolvedUrl]). Media links route as everywhere else; Reddit links go to the browser.
 */
internal object LemmyLinks {
    private val numeric = Regex("\\d+")

    fun route(url: String, baseUrl: String?): LinkTarget {
        val trimmed = url.trim()
        // Links in Lemmy markdown can be relative to the instance.
        val absolute = if (trimmed.startsWith("/") && !trimmed.startsWith("//") && baseUrl != null) baseUrl + trimmed else trimmed
        when (val generic = LinkRouter.route(absolute)) {
            is LinkTarget.Image, is LinkTarget.Video, is LinkTarget.Hosted -> return generic
            else -> Unit
        }
        val rest = absolute.substringAfter("://", missingDelimiterValue = "")
        if (rest.isEmpty()) return LinkTarget.External(absolute)
        val host = rest.substringBefore('/').substringBefore('?').substringBefore('#').substringAfter('@').lowercase()
        val segments = rest.substringAfter('/', "").substringBefore('?').substringBefore('#').split('/').filter { it.isNotEmpty() }
        val local = baseUrl?.let(LemmyJson::hostOf)
        if (host == local) localTarget(segments)?.let { return it }
        return if (isLemmyShaped(segments)) LinkTarget.ShareLink(absolute) else LinkTarget.External(absolute)
    }

    /** A profile on the instance; [name] is `name` or `name@host`, which lemmy-ui both understand. */
    fun userUrl(baseUrl: String, name: String): String = "$baseUrl/u/$name"

    /** A community's page on [baseUrl]; remote ones keep their `name@host` form, which Lemmy's web UI accepts. */
    fun communityUrl(baseUrl: String, name: String): String = "$baseUrl/c/$name"

    /**
     * The local link for a `/api/v3/resolve_object` answer (exactly one of post, comment, community or person),
     * or null when it found nothing.
     */
    fun resolvedUrl(baseUrl: String, resolved: JsonObject, mapper: LemmyJson): String? {
        resolved.obj("comment")?.let { view ->
            val comment = view.obj("comment")?.long("id") ?: return null
            val post = view.obj("post")?.long("id") ?: return null
            return "$baseUrl/post/$post/$comment"
        }
        resolved.obj("post")?.obj("post")?.long("id")?.let { return "$baseUrl/post/$it" }
        resolved.obj("community")?.obj("community")?.let { return "$baseUrl/c/${mapper.qualifiedName(it)}" }
        resolved.obj("person")?.obj("person")?.let { return userUrl(baseUrl, mapper.qualifiedName(it)) }
        return null
    }

    private fun localTarget(segments: List<String>): LinkTarget? {
        val (kind, id) = segments.getOrNull(0) to segments.getOrNull(1)
        if (id == null) return null
        return when (kind) {
            "post" -> if (id.matches(numeric)) LinkTarget.Post(id, segments.getOrNull(2)?.takeIf { it.matches(numeric) }) else null
            // A bare comment link doesn't say which post it's under: look it up like a remote one.
            "comment" -> null
            "c" -> pieFedPost(segments) ?: LinkTarget.Subreddit(id)
            "u" -> LinkTarget.User(id)
            else -> null
        }
    }

    private fun isLemmyShaped(segments: List<String>): Boolean = when (segments.getOrNull(0)) {
        "post", "comment" -> segments.getOrNull(1)?.matches(numeric) == true
        "c" -> segments.size == 2 || pieFedPost(segments) != null
        "u" -> segments.size == 2
        else -> false
    }

    /** PieFed's `/c/<community>/p/<id>[/<slug>]`. */
    private fun pieFedPost(segments: List<String>): LinkTarget.Post? {
        val id = segments.getOrNull(3)?.takeIf { segments[2] == "p" && it.matches(numeric) } ?: return null
        return LinkTarget.Post(id)
    }
}
