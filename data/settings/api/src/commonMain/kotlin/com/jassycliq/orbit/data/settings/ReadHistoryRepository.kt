package com.jassycliq.orbit.data.settings

import kotlinx.coroutines.flow.Flow

/** On-device read-post history (Apollo's ReadPostsTracker): up to 5,000 post ids, newest last. */
interface ReadHistoryRepository {
    /** Post ids without the `t3_` prefix, oldest first. */
    val readPostIds: Flow<List<String>>

    suspend fun markRead(postId: String)

    suspend fun clear()
}
