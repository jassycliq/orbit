package com.jassycliq.orbit.feature.post

import com.jassycliq.orbit.core.model.CommentRow
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.Post
import com.slack.circuit.runtime.CircuitUiState

data class PostState(
    val post: Post?,
    val rows: List<CommentRow>,
    val sort: CommentSort,
    val isLoading: Boolean,
    val isRefreshing: Boolean,
    val loadingMoreIds: Set<String>,
    val error: String?,
    val message: String?,
    /** Signed-in username, for showing Edit/Delete on your own posts and comments. */
    val username: String?,
    /** A non-Reddit link the UI should hand to the browser. */
    val externalUrl: String?,
    val eventSink: (PostEvent) -> Unit,
) : CircuitUiState {
    fun isMine(author: String): Boolean = username != null && author.equals(username, ignoreCase = true)
}
