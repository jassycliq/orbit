package com.jassycliq.orbit.core.model

/** What one swipe slot does (Apollo's Gestures settings). Each [SwipeList] offers some of these. */
enum class SwipeCommand { None, Upvote, Downvote, Save, Reply, Hide, Collapse, MarkRead }

/**
 * The four slots of a swipeable row. Leading slots fire on a rightward drag (Apollo's "Left Swipe"), trailing
 * slots on a leftward one; the long slot needs the longer drag ([LongSwipeTrigger]).
 */
enum class SwipeSlot { LeadingShort, LeadingLong, TrailingShort, TrailingLong }

/** What each [SwipeSlot] of a row does. */
data class SwipeSlots(
    val leadingShort: SwipeCommand,
    val leadingLong: SwipeCommand,
    val trailingShort: SwipeCommand,
    val trailingLong: SwipeCommand,
) {
    operator fun get(slot: SwipeSlot): SwipeCommand = when (slot) {
        SwipeSlot.LeadingShort -> leadingShort
        SwipeSlot.LeadingLong -> leadingLong
        SwipeSlot.TrailingShort -> trailingShort
        SwipeSlot.TrailingLong -> trailingLong
    }

    fun with(slot: SwipeSlot, command: SwipeCommand): SwipeSlots = when (slot) {
        SwipeSlot.LeadingShort -> copy(leadingShort = command)
        SwipeSlot.LeadingLong -> copy(leadingLong = command)
        SwipeSlot.TrailingShort -> copy(trailingShort = command)
        SwipeSlot.TrailingLong -> copy(trailingLong = command)
    }

    /** Stored form: the four command names in [SwipeSlot] order. */
    fun encode(): String = SwipeSlot.entries.joinToString(",") { get(it).name }

    companion object {
        /** Reads [encode]'s form back; null when it isn't four known commands. */
        fun decode(text: String?): SwipeSlots? {
            val commands = text?.split(",")?.map { name -> SwipeCommand.entries.firstOrNull { it.name == name } ?: return null }
            if (commands?.size != SwipeSlot.entries.size) return null
            return SwipeSlots(commands[0], commands[1], commands[2], commands[3])
        }
    }
}

/**
 * The lists whose swipes can be changed, with Apollo's defaults and the commands each offers. A command a
 * row can't do right now (a source without votes, a message that can't be upvoted) leaves its slot empty.
 */
enum class SwipeList(val defaults: SwipeSlots, val options: List<SwipeCommand>) {
    Posts(
        SwipeSlots(SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.Reply, SwipeCommand.Save),
        listOf(SwipeCommand.None, SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.Save, SwipeCommand.Reply, SwipeCommand.Hide),
    ),
    Comments(
        SwipeSlots(SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.Collapse, SwipeCommand.Reply),
        listOf(SwipeCommand.None, SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.Save, SwipeCommand.Reply, SwipeCommand.Collapse),
    ),
    Inbox(
        SwipeSlots(SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.MarkRead, SwipeCommand.Reply),
        listOf(SwipeCommand.None, SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.MarkRead, SwipeCommand.Reply),
    ),
    ProfilePosts(
        SwipeSlots(SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.Reply, SwipeCommand.Save),
        listOf(SwipeCommand.None, SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.Save, SwipeCommand.Reply, SwipeCommand.Hide),
    ),
    ProfileComments(
        SwipeSlots(SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.Save, SwipeCommand.Reply),
        listOf(SwipeCommand.None, SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.Save, SwipeCommand.Reply),
    ),
}

/**
 * Every list's swipe slots: Apollo's defaults unless the user changed them. Only changed lists are kept, so
 * "Restore Default Swipe Actions" is [Default] and a default changed in a later version reaches everyone who
 * never customized that list.
 */
data class SwipeLayouts(private val custom: Map<SwipeList, SwipeSlots> = emptyMap()) {
    operator fun get(list: SwipeList): SwipeSlots = custom[list] ?: list.defaults

    /** [list] with [slot] set to [command]; a command the list doesn't offer is ignored. */
    fun with(list: SwipeList, slot: SwipeSlot, command: SwipeCommand): SwipeLayouts {
        if (command !in list.options) return this
        val slots = get(list).with(slot, command)
        return SwipeLayouts(if (slots == list.defaults) custom - list else custom + (list to slots))
    }

    /** True when every list has Apollo's defaults. */
    val isDefault: Boolean get() = custom.isEmpty()

    /** The lists the user changed, in their stored form (see [SwipeSlots.encode]). */
    fun encode(): Map<SwipeList, String> = custom.mapValues { it.value.encode() }

    companion object {
        val Default = SwipeLayouts()

        /** Reads [encode]'s form back, dropping entries that don't parse or use commands their list lacks. */
        fun decode(stored: Map<SwipeList, String?>): SwipeLayouts = SwipeLayouts(
            stored.mapNotNull { (list, text) ->
                SwipeSlots.decode(text)
                    ?.takeIf { slots -> SwipeSlot.entries.all { slots[it] in list.options } && slots != list.defaults }
                    ?.let { list to it }
            }.toMap(),
        )
    }
}
