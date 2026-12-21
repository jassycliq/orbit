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
    val eventSink: (PostEvent) -> Unit,
) : CircuitUiState
