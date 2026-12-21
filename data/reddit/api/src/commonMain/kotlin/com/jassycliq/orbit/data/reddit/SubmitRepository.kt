package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.SubmitOptions

/** What the composer looks up while you write: subreddit rules for posting, and r/ u/ autocomplete. */
interface SubmitRepository {
    /**
     * Link flair templates and whether flair is required in [subreddit]. Subreddits without flair (or
     * that hide it from you) return [SubmitOptions.None] rather than failing.
     */
    suspend fun submitOptions(subreddit: String): SubmitOptions

    /** Subreddits whose names start with [query], for the r/ autocomplete and the subreddit field. */
    suspend fun autocompleteSubreddits(query: String): List<Subreddit>

    /** Usernames matching [query], for the u/ autocomplete. */
    suspend fun searchUsers(query: String): List<String>
}
