package com.jassycliq.orbit.core.model

/** What the floating jump button on the comments screen steps through. */
enum class JumpMode(val label: String) {
    /** Next top-level thread (Apollo's default). */
    Threads("Threads"),

    /** Comments posted since your last visit, falling back to threads when there are none. */
    NewComments("New comments"),
}

/** The nine places the jump button can sit: Left/Center/Right by Top/Middle/Bottom. */
enum class JumpHorizontal { Left, Center, Right }
enum class JumpVertical { Top, Middle, Bottom }

/**
 * When you last opened each post's comments, as one compact string (`id:seconds;…`, oldest first) so it
 * fits a single preference. Holds the [MAX] most recent posts.
 */
object VisitLog {
    const val MAX = 500

    fun decode(raw: String?): LinkedHashMap<String, Long> {
        val out = LinkedHashMap<String, Long>()
        raw?.split(';')?.forEach { entry ->
            val id = entry.substringBefore(':', "")
            val at = entry.substringAfter(':', "").toLongOrNull()
            if (id.isNotEmpty() && at != null) out[id] = at
        }
        return out
    }

    fun encode(visits: Map<String, Long>): String = visits.entries.joinToString(";") { "${it.key}:${it.value}" }

    /** Records a visit to [postId] at [atSeconds], moving it to the newest end and dropping the oldest past [max]. */
    fun record(raw: String?, postId: String, atSeconds: Long, max: Int = MAX): String {
        val visits = decode(raw)
        visits.remove(postId)
        visits[postId] = atSeconds
        while (visits.size > max) visits.remove(visits.keys.first())
        return encode(visits)
    }
}
