package com.jassycliq.orbit.core.model

/** A signed-in account on any service: [instance] is its server ("lemmy.world"), empty on Reddit. */
data class SourceAccount(val source: SourceKind, val instance: String, val username: String) {
    fun isOn(source: SourceKind, instance: String): Boolean = this.source == source && this.instance == instance
}

/**
 * Every signed-in account across the services, in the user's order, and what the app is on now: [source] and
 * [instance], with [active] the account it uses there (null while browsing signed out).
 */
data class AccountList(
    val accounts: List<SourceAccount> = emptyList(),
    val source: SourceKind = SourceKind.Reddit,
    val instance: String = "",
    val active: SourceAccount? = null,
) {
    /** The accounts signed in to [source] on [instance] (as typed). */
    fun accountsOn(source: SourceKind, instance: String): List<SourceAccount> {
        val server = ApiCredentials.normalizeInstance(instance).orEmpty().removePrefix("https://")
        return accounts.filter { it.isOn(source, if (source == SourceKind.Reddit) "" else server) }
    }

    /**
     * Takes in what one service says its accounts are: ones it no longer has go, new ones join the end, and the
     * rest keep their place.
     */
    fun merge(source: SourceKind, instance: String, usernames: List<String>): AccountList {
        val current = usernames.map { SourceAccount(source, instance, it) }
        val kept = accounts.filter { !it.isOn(source, instance) || it in current }
        return copy(accounts = kept + (current - kept.toSet()), active = active.takeUnless { it?.isOn(source, instance) == true && it !in current })
    }

    /** Moves the account at [from] to [to] (clamped to the list). */
    fun move(from: Int, to: Int): AccountList {
        if (from !in accounts.indices) return this
        val moved = accounts.toMutableList()
        val account = moved.removeAt(from)
        moved.add(to.coerceIn(0, moved.size), account)
        return copy(accounts = moved)
    }
}

/** What the account switcher asks for. */
sealed interface AccountChange {
    data class SwitchTo(val account: SourceAccount) : AccountChange
    data class SignOut(val account: SourceAccount) : AccountChange
    data class Move(val from: Int, val to: Int) : AccountChange
}
