package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.SubmitOptions
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.data.source.SourceSessionScope
import com.jassycliq.orbit.data.source.SubmitRepository
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/** Composer lookups on Lemmy. Lemmy has no post flair, so [submitOptions] is always none. */
@Inject
@SingleIn(SourceSessionScope::class)
internal class LemmySubmitRepository(private val api: LemmyApiClient) : SubmitRepository {

    override suspend fun submitOptions(community: String): SubmitOptions = SubmitOptions.None

    override suspend fun autocompleteCommunities(query: String): List<Subreddit> {
        if (query.isBlank()) return emptyList()
        val root = api.get("/search", mapOf("q" to query, "type_" to "Communities", "listing_type" to "All", "sort" to "TopAll", "limit" to LOOKUP_LIMIT))
        val mapper = api.mapper()
        return root.arr("communities").map(mapper::community)
    }

    override suspend fun searchUsers(query: String): List<String> {
        if (query.length < 2) return emptyList()
        val root = api.get("/search", mapOf("q" to query, "type_" to "Users", "listing_type" to "All", "sort" to "TopAll", "limit" to LOOKUP_LIMIT))
        val mapper = api.mapper()
        return root.arr("users").map { mapper.qualifiedName(it.obj("person")) }
    }

    private companion object {
        const val LOOKUP_LIMIT = 10
    }
}
