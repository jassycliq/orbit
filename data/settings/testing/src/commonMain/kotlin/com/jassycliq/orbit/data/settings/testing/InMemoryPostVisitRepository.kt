package com.jassycliq.orbit.data.settings.testing

import com.jassycliq.orbit.data.settings.PostVisitRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@Inject
@SingleIn(AppScope::class)
class InMemoryPostVisitRepository : PostVisitRepository {
    val visits = mutableMapOf<String, Long>()

    override suspend fun recordVisit(postId: String, nowSeconds: Long): Long? = visits.put(postId, nowSeconds)
}
