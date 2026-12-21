package com.jassycliq.orbit.core.model

/** Which part of a comment collapses it when tapped (Apollo's "Tap to Collapse…", default Both). */
enum class CollapseTapTarget {
    /** The author row and the text. */
    Both,

    /** Only the author row, so taps on the text (links, selecting) never collapse. */
    Header,

    /** Only the text. */
    Body,

    /** Taps never collapse; swipes and the ••• menu still do. */
    Off,
}

/** What the comments screen remembers when you pick a sort. Per post is the [tweak-only] alternative to per subreddit. */
enum class CommentSortMemory { Off, Subreddit, Post }

/**
 * Which comment sort a post opens with, following Apollo: a sort you picked for this post (per-post memory),
 * then the subreddit's suggested sort (unless "Ignore Suggested Sort" is on), then the sort you last picked
 * in this subreddit (per-subreddit memory), then the default. A sort the source doesn't offer is skipped.
 */
object CommentSortChoice {
    fun resolve(
        default: CommentSort,
        offered: List<CommentSort>,
        suggested: CommentSort?,
        ignoreSuggested: Boolean,
        rememberedForPost: CommentSort?,
        rememberedForSubreddit: CommentSort?,
    ): CommentSort {
        val candidates = listOf(
            rememberedForPost,
            suggested.takeUnless { ignoreSuggested },
            rememberedForSubreddit,
            default,
        )
        return candidates.firstOrNull { it != null && it in offered } ?: offered.firstOrNull() ?: default
    }
}

/**
 * Remembered comment sorts as one compact string (`key=Sort;…`, oldest first) so they fit a single preference.
 * Keys are subreddit names or post ids, which never hold `=` or `;`. Keeps the [MAX] most recent.
 */
object SortMemoryLog {
    const val MAX = 500

    fun decode(raw: String?): LinkedHashMap<String, CommentSort> {
        val out = LinkedHashMap<String, CommentSort>()
        raw?.split(';')?.forEach { entry ->
            val key = entry.substringBefore('=', "")
            val sort = CommentSort.entries.firstOrNull { it.name == entry.substringAfter('=', "") }
            if (key.isNotEmpty() && sort != null) out[key] = sort
        }
        return out
    }

    fun encode(sorts: Map<String, CommentSort>): String = sorts.entries.joinToString(";") { "${it.key}=${it.value.name}" }

    /** Remembers [sort] for [key] as the newest entry, dropping the oldest past [max]. */
    fun record(raw: String?, key: String, sort: CommentSort, max: Int = MAX): String {
        val sorts = decode(raw)
        sorts.remove(key)
        sorts[key] = sort
        while (sorts.size > max) sorts.remove(sorts.keys.first())
        return encode(sorts)
    }
}

/**
 * Find in Comments: the loaded comments whose text or author contains [query] (ignoring case), in thread
 * order, and which one is selected. Next and previous wrap around.
 */
data class CommentFind(val query: String = "", val matchIds: List<String> = emptyList(), val current: Int = 0) {
    val currentId: String? get() = matchIds.getOrNull(current)

    fun next(): CommentFind = if (matchIds.isEmpty()) this else copy(current = (current + 1) % matchIds.size)

    fun previous(): CommentFind = if (matchIds.isEmpty()) this else copy(current = (current - 1 + matchIds.size) % matchIds.size)

    /** Searches [roots] for [newQuery], staying on the selected comment when it still matches. */
    fun search(roots: List<CommentNode>, newQuery: String): CommentFind {
        val ids = matches(roots, newQuery)
        val keep = currentId?.let { ids.indexOf(it) }?.takeIf { it >= 0 } ?: 0
        return CommentFind(newQuery, ids, keep)
    }

    companion object {
        fun matches(roots: List<CommentNode>, query: String): List<String> {
            val needle = query.trim()
            if (needle.isEmpty()) return emptyList()
            val out = ArrayList<String>()
            fun visit(node: CommentNode) {
                if (node !is CommentNode.Comment) return
                if (node.body.contains(needle, ignoreCase = true) || node.author.contains(needle, ignoreCase = true)) out += node.id
                node.replies.forEach(::visit)
            }
            roots.forEach(::visit)
            return out
        }
    }
}
