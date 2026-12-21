package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.FlairTemplate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

/** Parsers for the composer's lookups: flair templates, post requirements and user search. */
internal object SubmitJson {

    /** `/r/{sr}/api/link_flair_v2` is a bare array of templates. */
    fun flairTemplates(root: JsonElement): List<FlairTemplate> =
        (root as? JsonArray).orEmpty().mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj.str("id") ?: return@mapNotNull null
            val text = obj.str("text").orEmpty().ifBlank { richText(obj) }
            FlairTemplate(
                id = id,
                text = text,
                isEditable = obj.bool("text_editable") == true,
                backgroundColor = obj.str("background_color")?.takeIf { it.startsWith("#") },
                darkText = obj.str("text_color") != "light",
            )
        }

    /** `/api/v1/{sr}/post_requirements`. */
    fun isFlairRequired(root: JsonElement): Boolean = (root as? JsonObject)?.bool("is_flair_required") == true

    /** `/users/search` is a Listing of `t2` accounts. */
    fun userNames(root: JsonElement): List<String> {
        val children = ((root as? JsonObject)?.get("data") as? JsonObject)?.get("children") as? JsonArray
        return children.orEmpty().mapNotNull { child ->
            val obj = child as? JsonObject ?: return@mapNotNull null
            if (obj.str("kind") != "t2") return@mapNotNull null
            (obj["data"] as? JsonObject)?.str("name")
        }
    }

    /** Emoji-only flair has no `text`; fall back to the text parts of its richtext. */
    private fun richText(obj: JsonObject): String =
        (obj["richtext"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.takeIf { p -> p.str("e") == "text" }?.str("t") }
            .joinToString("").trim()

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
}
