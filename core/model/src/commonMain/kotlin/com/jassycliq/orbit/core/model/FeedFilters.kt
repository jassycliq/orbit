package com.jassycliq.orbit.core.model

/**
 * Apollo's Filters & Blocks for posts, kept on the device: a filtered keyword hides any post whose title,
 * link or flair contains it, and a filtered subreddit is left out of r/all and r/popular.
 */
data class FeedFilters(
    val keywords: List<String> = emptyList(),
    val subreddits: List<String> = emptyList(),
) {
    val isEmpty: Boolean get() = keywords.isEmpty() && subreddits.isEmpty()

    /** True when [post] should be left out of the feed for [feedSubreddit] (null = Home). */
    fun hides(post: Post, feedSubreddit: String?): Boolean {
        if (isPrediction(post)) return true
        if (appliesSubredditFilters(feedSubreddit) && subreddits.any { it.equals(post.subreddit, ignoreCase = true) }) return true
        if (keywords.isEmpty()) return false
        val haystacks = listOfNotNull(post.title, post.url, post.domain, post.flair)
        return keywords.any { keyword -> haystacks.any { it.contains(keyword, ignoreCase = true) } }
    }

    fun withKeyword(keyword: String): FeedFilters {
        val k = normalizeKeyword(keyword) ?: return this
        return if (keywords.any { it.equals(k, ignoreCase = true) }) this else copy(keywords = keywords + k)
    }

    fun withoutKeyword(keyword: String): FeedFilters = copy(keywords = keywords.filterNot { it.equals(keyword, ignoreCase = true) })

    fun withSubreddit(name: String): FeedFilters {
        val s = normalizeSubreddit(name) ?: return this
        return if (subreddits.any { it.equals(s, ignoreCase = true) }) this else copy(subreddits = (subreddits + s).sortedWith(String.CASE_INSENSITIVE_ORDER))
    }

    fun withoutSubreddit(name: String): FeedFilters = copy(subreddits = subreddits.filterNot { it.equals(name, ignoreCase = true) })

    fun isSubredditFiltered(name: String): Boolean = subreddits.any { it.equals(name, ignoreCase = true) }

    companion object {
        // Reddit Predictions posts link to the subreddit's predictions page (`reddit.com/r/x/predictions?…`).
        private val PREDICTIONS = Regex("""^https?://([a-z0-9-]+\.)?reddit\.com/r/[A-Za-z0-9_]+/predictions(/|\?|#|$)""", RegexOption.IGNORE_CASE)

        /** Apollo leaves Reddit Predictions posts out of every feed: they can't be shown or voted on outside Reddit. */
        fun isPrediction(post: Post): Boolean = PREDICTIONS.containsMatchIn(post.url)

        /** Filtered subreddits only apply to the r/all and r/popular feeds, as in Apollo. */
        fun appliesSubredditFilters(feedSubreddit: String?): Boolean =
            feedSubreddit != null && (feedSubreddit.equals("all", ignoreCase = true) || feedSubreddit.equals("popular", ignoreCase = true))

        fun normalizeKeyword(raw: String): String? = raw.trim().takeIf { it.isNotEmpty() }

        /** Accepts "r/name", "/r/name" or "name"; null when it isn't a valid subreddit name. */
        fun normalizeSubreddit(raw: String): String? =
            raw.trim().removePrefix("/").removePrefix("r/").removePrefix("R/").trim('/')
                .takeIf { it.isNotEmpty() && it.all { c -> c.isLetterOrDigit() || c == '_' } }
    }
}
