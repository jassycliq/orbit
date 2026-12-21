package com.jassycliq.orbit.core.model

/**
 * Apollo's read-post history: post ids (no `t3_` prefix), oldest first and newest last, capped at [MAX].
 * Reading a post again moves it to the end.
 */
object ReadHistory {
    const val MAX = 5000

    fun append(ids: List<String>, id: String, max: Int = MAX): List<String> {
        if (id.isBlank()) return ids
        if (ids.lastOrNull() == id) return ids
        val next = ids.filterNot { it == id } + id
        return if (next.size > max) next.takeLast(max) else next
    }

    /**
     * One page of the Recently Read list, newest first. [after] is the cursor from the previous page (an
     * offset into the newest-first list); the returned cursor is null on the last page.
     */
    fun page(ids: List<String>, after: String?, size: Int): Pair<List<String>, String?> {
        val newestFirst = ids.asReversed()
        val start = after?.toIntOrNull()?.coerceIn(0, newestFirst.size) ?: 0
        val end = (start + size).coerceAtMost(newestFirst.size)
        val next = end.takeIf { it < newestFirst.size }?.toString()
        return newestFirst.subList(start, end).toList() to next
    }
}
