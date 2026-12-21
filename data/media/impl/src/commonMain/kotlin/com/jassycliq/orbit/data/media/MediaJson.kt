package com.jassycliq.orbit.data.media

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/** Imgur API v3 responses (`data` objects). */
internal object ImgurJson {
    const val API = "https://api.imgur.com/3"

    /** An album's entries, each captioned by its description or title (a lone image falls back to the album's title). */
    fun album(data: JsonObject): List<ResolvedMedia> {
        val images = (data["images"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        val title = data.str("title")
        return images.mapNotNull { entry ->
            image(entry)?.let { if (it.caption == null && images.size == 1) it.copy(caption = title) else it }
        }
    }

    /** One image. Animated ones play their mp4, with Imgur's still as the poster. */
    fun image(image: JsonObject?): ResolvedMedia? {
        image ?: return null
        val link = image.str("link") ?: return null
        val mp4 = image.str("mp4").takeIf { image.bool("animated") == true || image.str("type")?.startsWith("video/") == true }
        val animated = mp4 != null
        return ResolvedMedia(
            url = mp4 ?: link,
            isVideo = animated,
            hasSound = image.bool("has_sound") == true,
            width = image.int("width") ?: 0,
            height = image.int("height") ?: 0,
            caption = (image.str("description") ?: image.str("title"))?.takeIf { it.isNotBlank() },
            posterUrl = if (animated) image.str("id")?.let { "https://i.imgur.com/${it}h.jpg" } else null,
        )
    }

}

/** RedGIFs API v2 responses. */
internal object RedGifsJson {
    const val API = "https://api.redgifs.com/v2"

    fun token(body: JsonObject?): String? = body?.str("token")

    /** `gif`: the HD mp4 (SD when there's no HD), its poster, and whether it has sound. */
    fun gif(body: JsonObject): ResolvedMedia? {
        val gif = body["gif"] as? JsonObject ?: return null
        val urls = gif["urls"] as? JsonObject ?: return null
        val url = urls.str("hd") ?: urls.str("sd") ?: return null
        return ResolvedMedia(
            url = url,
            isVideo = true,
            hasSound = gif.bool("hasAudio") == true,
            width = gif.int("width") ?: 0,
            height = gif.int("height") ?: 0,
            posterUrl = urls.str("poster") ?: urls.str("thumbnail"),
        )
    }

}

/** Streamable's public video API. */
internal object StreamableJson {
    const val API = "https://api.streamable.com"

    /** The mp4 (the mobile one when that's all there is) with its thumbnail. Links can be protocol-relative. */
    fun video(body: JsonObject): ResolvedMedia? {
        val files = body["files"] as? JsonObject ?: return null
        val file = (files["mp4"] ?: files["mp4-mobile"]) as? JsonObject ?: return null
        val url = file.str("url")?.let(::absolute) ?: return null
        return ResolvedMedia(
            url = url,
            isVideo = true,
            hasSound = true,
            width = file.int("width") ?: 0,
            height = file.int("height") ?: 0,
            caption = body.str("title")?.takeIf { it.isNotBlank() },
            posterUrl = body.str("thumbnail_url")?.let(::absolute),
        )
    }

    /** Streamable's `status` 1 means the upload is still processing. */
    fun isProcessing(body: JsonObject): Boolean = body.int("status") == 1


    private fun absolute(url: String) = if (url.startsWith("//")) "https:$url" else url
}

internal fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
internal fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
internal fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
