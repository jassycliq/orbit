package com.jassycliq.orbit.core.model

/** The Search tab's recent searches: newest first, no repeats (ignoring case), at most [MAX]. */
object RecentSearches {
    const val MAX = 10

    /** [recent] with [query] moved (or added) to the top. Blank queries leave the list as it is. */
    fun add(recent: List<String>, query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return recent
        return (listOf(trimmed) + recent.filterNot { it.equals(trimmed, ignoreCase = true) }).take(MAX)
    }

    fun remove(recent: List<String>, query: String): List<String> = recent.filterNot { it.equals(query.trim(), ignoreCase = true) }
}
