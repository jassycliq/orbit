package com.jassycliq.orbit.core.model

/** Apollo's saved categories: local labels for saved posts and comments, listed A-Z after "All". */
object SavedCategories {
    const val MAX_LENGTH = 40

    /** Trims and collapses whitespace; null when nothing is left. */
    fun normalize(name: String): String? =
        name.trim().split(Regex("\\s+")).joinToString(" ").take(MAX_LENGTH).trim().takeIf { it.isNotEmpty() }

    /** Case-insensitive A-Z, without duplicates that differ only by case. */
    fun sorted(names: Collection<String>): List<String> =
        names.distinctBy { it.lowercase() }.sortedWith(String.CASE_INSENSITIVE_ORDER)

    /** The items in [category], or all of them when [category] is null ("All"). */
    fun <T> filter(items: List<T>, assignments: Map<String, String>, category: String?, fullname: (T) -> String): List<T> =
        if (category == null) items else items.filter { assignments[fullname(it)].equals(category, ignoreCase = true) }
}
