package com.jassycliq.orbit.data.settings.testing

import com.jassycliq.orbit.core.model.ReadHistory
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

@Inject
@SingleIn(AppScope::class)
class InMemoryReadHistoryRepository : ReadHistoryRepository {
    override val readPostIds = MutableStateFlow(emptyList<String>())

    override suspend fun markRead(postId: String) = readPostIds.update { ReadHistory.append(it, postId.removePrefix("t3_")) }

    override suspend fun clear() {
        readPostIds.value = emptyList()
    }
}
