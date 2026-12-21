package com.jassycliq.orbit.feature.composer

import androidx.compose.ui.text.input.TextFieldValue
import com.jassycliq.orbit.core.model.MarkdownAction
import com.jassycliq.orbit.core.model.PostKind
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface ComposerEvent : CircuitUiEvent {
    data class BodyChanged(val value: TextFieldValue) : ComposerEvent
    data class Format(val action: MarkdownAction) : ComposerEvent
    data class SubredditChanged(val value: String) : ComposerEvent
    data class TitleChanged(val value: String) : ComposerEvent
    data class UrlChanged(val value: String) : ComposerEvent
    data class KindChanged(val kind: PostKind) : ComposerEvent
    data object ToggleNsfw : ComposerEvent
    data object ToggleSpoiler : ComposerEvent
    data class ShowPreview(val show: Boolean) : ComposerEvent
    data object Submit : ComposerEvent
    data object DismissError : ComposerEvent

    /** Close button / back: asks first when there's a draft to lose. */
    data object Close : ComposerEvent
    data object ConfirmDiscard : ComposerEvent
    data object KeepEditing : ComposerEvent
}
