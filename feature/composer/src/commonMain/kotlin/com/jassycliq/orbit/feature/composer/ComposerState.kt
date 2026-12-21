package com.jassycliq.orbit.feature.composer

import androidx.compose.ui.text.input.TextFieldValue
import com.jassycliq.orbit.core.model.FlairTemplate
import com.jassycliq.orbit.core.model.MentionKind
import com.jassycliq.orbit.core.model.PostFlair
import com.jassycliq.orbit.core.model.PostKind
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.slack.circuit.runtime.CircuitUiState

data class ComposerState(
    val mode: ComposerScreen.Mode,
    val title: String,
    val submitLabel: String,
    /** Markdown body (comment text, or a text post's body). */
    val body: TextFieldValue,
    /** False for link, image and crosspost posts, which have no body (and so no markdown bar). */
    val hasBody: Boolean,
    /** New posts and crossposts only. */
    val post: PostFields?,
    val showPreview: Boolean,
    val isSubmitting: Boolean,
    val canSubmit: Boolean,
    /** Shown as a dialog with Retry; the draft is kept. */
    val error: String?,
    val confirmDiscard: Boolean,
    /** There's unsent text, so system back asks before discarding it (like the Close button). */
    val guardsBack: Boolean,
    /** Inline r/ or u/ autocomplete for the mention right before the caret. */
    val mentions: MentionSuggestions?,
    /** A photo picked from the markdown bar is uploading; it's inserted as a link when done. */
    val isUploadingPhoto: Boolean,
    /** A failed photo upload (or a missing Imgur key), shown as a dialog. */
    val uploadError: String?,
    val eventSink: (ComposerEvent) -> Unit,
) : CircuitUiState

data class PostFields(
    val subreddit: String,
    /** Autocomplete under the subreddit field while it's being typed. */
    val subredditSuggestions: List<Suggestion>,
    val title: String,
    val kind: PostKind,
    val url: String,
    val image: ImageAttachment?,
    /** Set when crossposting: the post being shared. */
    val crosspost: ComposerScreen.Crosspost?,
    val isNsfw: Boolean,
    val isSpoiler: Boolean,
    val flair: FlairPicker,
    /** What's still missing, shown under the fields. */
    val problem: String?,
)

/** The subreddit's flair templates and the chosen one. Hidden when the subreddit has none. */
data class FlairPicker(
    val templates: List<FlairTemplate>,
    val selected: PostFlair?,
    val isRequired: Boolean,
    val isLoading: Boolean,
)

/** The image of an image post. [preview] is the picked bytes, or the uploaded URL after a restore. */
data class ImageAttachment(val preview: Any, val label: String, val status: UploadStatus)

sealed interface UploadStatus {
    data object Uploading : UploadStatus
    data class Uploaded(val url: String) : UploadStatus
    data class Failed(val message: String) : UploadStatus
}

data class MentionSuggestions(val kind: MentionKind, val items: List<Suggestion>)

/** [memberCount] is set for subreddits that report one. */
data class Suggestion(val name: String, val memberCount: Int?, val iconUrl: String?)
