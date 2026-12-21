package com.jassycliq.orbit.feature.composer

import androidx.compose.ui.text.input.TextFieldValue
import com.jassycliq.orbit.core.model.PostKind
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.slack.circuit.runtime.CircuitUiState

data class ComposerState(
    val mode: ComposerScreen.Mode,
    val title: String,
    val submitLabel: String,
    /** Markdown body (comment text, or a text post's body). */
    val body: TextFieldValue,
    /** New posts only. */
    val post: PostFields?,
    val showPreview: Boolean,
    val isSubmitting: Boolean,
    val canSubmit: Boolean,
    /** Shown as a dialog with Retry; the draft is kept. */
    val error: String?,
    val confirmDiscard: Boolean,
    val eventSink: (ComposerEvent) -> Unit,
) : CircuitUiState

data class PostFields(
    val subreddit: String,
    val title: String,
    val kind: PostKind,
    val url: String,
    val isNsfw: Boolean,
    val isSpoiler: Boolean,
    /** What's still missing, shown under the fields. */
    val problem: String?,
)
