package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.SubmitOptions
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.data.source.SourceKey
import com.jassycliq.orbit.data.source.SourceSessionScope
import com.jassycliq.orbit.data.source.SubmitRepository
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Inject
@SingleIn(SourceSessionScope::class)
@ContributesIntoMap(SourceSessionScope::class, binding = binding<SubmitRepository>())
@SourceKey(SourceKind.Reddit)
internal class SubmitRepositoryImpl(private val api: RedditApiClient) : SubmitRepository {

    override suspend fun submitOptions(community: String): SubmitOptions = coroutineScope {
        val sr = PostSubmission.normalizeSubreddit(community)
        if (sr.isBlank()) return@coroutineScope SubmitOptions.None
        // Both endpoints 403 for subreddits that hide flair or restrict posting; treat that as "none".
        val flairs = async { orNull { SubmitJson.flairTemplates(api.get("/r/$sr/api/link_flair_v2")) }.orEmpty() }
        val required = async { orNull { SubmitJson.isFlairRequired(api.get("/api/v1/$sr/post_requirements")) } ?: false }
        SubmitOptions(flairs.await(), required.await())
    }

    override suspend fun autocompleteCommunities(query: String): List<Subreddit> {
        if (query.isBlank()) return emptyList()
        val root = api.get(
            "/api/subreddit_autocomplete_v2",
            mapOf("query" to query, "limit" to "10", "include_over_18" to "true", "include_profiles" to "false", "typeahead_active" to "true"),
        )
        return RedditJson.subredditListing(root).items
    }

    override suspend fun searchUsers(query: String): List<String> {
        if (query.length < 2) return emptyList()
        return SubmitJson.userNames(api.get("/users/search", mapOf("q" to query, "limit" to "10", "typeahead_active" to "true")))
    }

    /** Lookups Reddit refuses (private or banned communities) read as "none". */
    private suspend fun <T> orNull(block: suspend () -> T): T? = try {
        block()
    } catch (_: RedditApiException) {
        null
    }
}
