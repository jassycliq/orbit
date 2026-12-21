package com.jassycliq.orbit.core.model

/**
 * A community's about page: what the feed header, Sidebar screen and Subscribe/Favorite toggles show. Sources
 * fill what they have: Lemmy has no active-user count, banners are optional everywhere.
 */
data class CommunityInfo(
    val community: Subreddit,
    /** Whether the signed-in user subscribes (always false signed out). */
    val isSubscribed: Boolean,
    /** The long description (Reddit's sidebar, Lemmy's community description), as markdown. */
    val sidebar: String,
    val bannerUrl: String? = null,
    /** Users online now, where the source reports it. */
    val activeUsers: Long? = null,
    /** Creation time in epoch seconds, or 0 when unknown. */
    val createdUtc: Long = 0,
)

/** One of a community's rules. */
data class CommunityRule(val title: String, val description: String)

/**
 * A saved group of communities shown as one feed (Reddit's multireddits). [path] is the source's own id for it
 * (Reddit: `/user/name/m/multi`); [communities] are opened together as `a+b+c`.
 */
data class Multireddit(
    val path: String,
    val name: String,
    val communities: List<String>,
    val iconUrl: String? = null,
) {
    /** The feed spec for [FeedTarget]: every community joined with `+`, or null when it's empty. */
    val feed: String? get() = communities.takeIf { it.isNotEmpty() }?.joinToString("+")
}

/**
 * The feeds the Posts tab can open, as the `community` argument the data API takes: null = Home (the front
 * page), "popular", "all", a single community, or several joined with `+` (a multireddit).
 */
object FeedTarget {
    const val POPULAR = "popular"
    const val ALL = "all"

    /** Popular or All: the feeds that "Exclude Subscriptions" and subreddit filters apply to. */
    fun isAggregate(feed: String?): Boolean =
        feed != null && (feed.equals(POPULAR, ignoreCase = true) || feed.equals(ALL, ignoreCase = true))

    /** The one community a feed shows, or null for Home, Popular, All and multis. */
    fun singleCommunity(feed: String?): String? =
        feed?.takeIf { it.isNotBlank() && '+' !in it && !isAggregate(it) }

    /** "r/name", "/r/name", "c/name", "!name" or "name" to "name"; null when nothing is left. */
    fun normalize(raw: String): String? =
        raw.trim().removePrefix("/").let { s ->
            listOf("r/", "R/", "c/", "C/", "!").fold(s) { acc, prefix -> acc.removePrefix(prefix) }
        }.trim('/', ' ').takeIf { it.isNotEmpty() && ' ' !in it }
}

/**
 * Apollo's subreddit list: Favorites in your order, then subscriptions A-Z under letter headers (with a section
 * index), filtered by the search field.
 */
object CommunityList {
    /** The header a community files under: its first letter, uppercased, or `#` for digits and symbols. */
    fun indexLetter(name: String): Char {
        val first = name.firstOrNull { it != '_' }?.uppercaseChar() ?: return '#'
        return if (first in 'A'..'Z') first else '#'
    }

    /** [communities] A-Z grouped by [indexLetter], with `#` first. */
    fun sections(communities: List<Subreddit>): List<Pair<Char, List<Subreddit>>> =
        communities.sortedBy { it.name.lowercase() }
            .groupBy { indexLetter(it.name) }
            .toList()
            .sortedBy { (letter, _) -> if (letter == '#') ' ' else letter }

    /** Communities whose name or title contains [query] (case-insensitive); all of them for a blank query. */
    fun filter(communities: List<Subreddit>, query: String): List<Subreddit> {
        val q = FeedTarget.normalize(query) ?: return communities
        return communities.filter { it.name.contains(q, ignoreCase = true) || it.title.contains(q, ignoreCase = true) }
    }

    fun isFavorite(favorites: List<String>, name: String): Boolean = favorites.any { it.equals(name, ignoreCase = true) }

    /** [favorites] with [name] added at the end or removed (case-insensitive; the stored spelling wins). */
    fun toggleFavorite(favorites: List<String>, name: String, favorite: Boolean): List<String> = when {
        favorite && !isFavorite(favorites, name) -> favorites + name
        !favorite -> favorites.filterNot { it.equals(name, ignoreCase = true) }
        else -> favorites
    }

    /** Moves the favorite at [from] to [to]; out-of-range moves change nothing. */
    fun move(favorites: List<String>, from: Int, to: Int): List<String> {
        if (from !in favorites.indices || to !in favorites.indices || from == to) return favorites
        return favorites.toMutableList().apply { add(to, removeAt(from)) }
    }

    /**
     * "Exclude Subscriptions" on Popular/All: true when [post] comes from a community you subscribe to
     * ([subscribed] names, any case) and [feed] is Popular or All.
     */
    fun excludes(post: Post, feed: String?, subscribed: Set<String>): Boolean =
        FeedTarget.isAggregate(feed) && post.subreddit.lowercase() in subscribed
}
