package com.jassycliq.orbit.data.source.active

import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.SubmitOptions
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.data.source.SubmitRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/** The [SubmitRepository] features get: composer lookups on the picked source. */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class ActiveSubmitRepository(
    private val sources: Map<SourceKind, SubmitRepository>,
    private val active: ActiveSource,
) : SubmitRepository {

    private suspend fun source(): SubmitRepository = sources.pick(active.current())

    override suspend fun submitOptions(community: String): SubmitOptions = source().submitOptions(community)

    override suspend fun autocompleteCommunities(query: String): List<Subreddit> = source().autocompleteCommunities(query)

    override suspend fun searchUsers(query: String): List<String> = source().searchUsers(query)
}
