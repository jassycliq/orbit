package com.jassycliq.orbit.core.model

/**
 * The signed-in Reddit accounts, in the user's order, and which one is active. Usernames compare
 * case-insensitively, like Reddit's. Pure so the switching rules are unit tested.
 */
data class Accounts(val usernames: List<String> = emptyList(), val active: String? = null) {

    val isEmpty: Boolean get() = usernames.isEmpty()

    fun contains(username: String): Boolean = usernames.any { it.equals(username, ignoreCase = true) }

    /** Adds (or refreshes the casing of) [username] and makes it active. Existing accounts keep their place. */
    fun add(username: String): Accounts {
        val index = usernames.indexOfFirst { it.equals(username, ignoreCase = true) }
        val names = if (index < 0) usernames + username else usernames.toMutableList().also { it[index] = username }
        return Accounts(names, username)
    }

    /** Makes [username] active; unknown names leave the accounts unchanged. */
    fun switchTo(username: String): Accounts {
        val match = usernames.firstOrNull { it.equals(username, ignoreCase = true) } ?: return this
        return copy(active = match)
    }

    /** Drops [username]. If it was active, the first remaining account takes over (or none). */
    fun remove(username: String): Accounts {
        val names = usernames.filterNot { it.equals(username, ignoreCase = true) }
        val wasActive = active?.equals(username, ignoreCase = true) == true
        return Accounts(names, if (wasActive) names.firstOrNull() else active)
    }

    /** Moves the account at [from] to [to] (both clamped to the list). */
    fun move(from: Int, to: Int): Accounts {
        if (from !in usernames.indices) return this
        val names = usernames.toMutableList()
        val name = names.removeAt(from)
        names.add(to.coerceIn(0, names.size), name)
        return copy(usernames = names)
    }
}
