package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.CommunityRule
import com.jassycliq.orbit.core.model.Multireddit
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/** Maps Reddit's subreddit about, rules, moderators and multireddit JSON. */
internal object RedditCommunityJson {

    /** `/r/{name}/about`: a `t5` thing. */
    fun about(root: JsonElement): CommunityInfo {
        val data = root.obj("data") ?: error("Reddit didn't return this subreddit.")
        return CommunityInfo(
            community = RedditJson.subreddit(data),
            isSubscribed = data.bool("user_is_subscriber") == true,
            sidebar = data.str("description").orEmpty(),
            bannerUrl = listOf("banner_background_image", "mobile_banner_image", "banner_img")
                .firstNotNullOfOrNull { key -> data.str(key)?.takeIf { it.startsWith("http") }?.substringBefore('?') },
            activeUsers = data.long("active_user_count") ?: data.long("accounts_active"),
            createdUtc = data.long("created_utc") ?: 0,
        )
    }

    /** `/r/{name}/about/rules`. */
    fun rules(root: JsonElement): List<CommunityRule> =
        (root as? JsonObject)?.arr("rules").orEmpty().mapNotNull { rule ->
            val obj = rule as? JsonObject ?: return@mapNotNull null
            val title = obj.str("short_name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            CommunityRule(title, obj.str("description").orEmpty())
        }

    /** `/r/{name}/about/moderators`: a UserList. */
    fun moderators(root: JsonElement): List<String> =
        root.obj("data")?.arr("children").orEmpty().mapNotNull { (it as? JsonObject)?.str("name") }

    /** `/api/multi/mine`: an array of LabeledMulti things, returned A-Z. */
    fun multireddits(root: JsonElement): List<Multireddit> =
        (root as? JsonArray).orEmpty().mapNotNull { multi(it) }.sortedBy { it.name.lowercase() }

    /** One LabeledMulti (the list's items, and what adding a subreddit answers with). */
    fun multi(element: JsonElement): Multireddit? {
        val data = element.obj("data") ?: return null
        val path = data.str("path") ?: return null
        return Multireddit(
            path = path,
            name = data.str("display_name") ?: data.str("name").orEmpty(),
            communities = data.arr("subreddits").orEmpty().mapNotNull { (it as? JsonObject)?.str("name") },
            iconUrl = data.str("icon_url")?.takeIf { it.startsWith("http") },
        )
    }

    private fun JsonElement.obj(key: String): JsonObject? = (this as? JsonObject)?.get(key) as? JsonObject
    private fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
}
