package com.jassycliq.orbit.core.model

/** Someone on your Reddit friends list, with when you added them. */
data class Friend(val name: String, val sinceUtcSeconds: Long)

/** Someone you blocked; [sinceUtcSeconds] is 0 where the source doesn't say when. */
data class BlockedUser(val name: String, val sinceUtcSeconds: Long = 0)
