package com.jassycliq.orbit.data.source

import com.jassycliq.orbit.core.model.SubmitOptions
import com.jassycliq.orbit.core.model.Subreddit

/** What the composer looks up while you write: community rules for posting, and community/user autocomplete. */
interface SubmitRepository {
    /**
     * Flair templates and whether flair is required in [community]. Communities without flair, and sources
     * without [com.jassycliq.orbit.core.model.SourceFeature.PostFlair], return [SubmitOptions.None] rather than failing.
     */
    suspend fun submitOptions(community: String): SubmitOptions

    /** Communities whose names start with [query], for the community autocomplete and field. */
    suspend fun autocompleteCommunities(query: String): List<Subreddit>

    /** Usernames matching [query], for the u/ autocomplete. */
    suspend fun searchUsers(query: String): List<String>
}
