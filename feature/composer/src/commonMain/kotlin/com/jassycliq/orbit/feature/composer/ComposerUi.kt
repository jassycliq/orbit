package com.jassycliq.orbit.feature.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

/**
 * Apollo-style composer: the thing you're replying to on top, a markdown editor with a Write/Preview
 * switch, and the formatting bar (with inline r/ u/ autocomplete) docked above the keyboard. New posts
 * add the subreddit picker, Text/Link/Image types and flair; crossposts reuse the same fields.
 * Failures keep the draft and offer Retry.
 */
@CircuitInject(ComposerScreen::class, AppScope::class)
@Composable
fun ComposerUi(state: ComposerState, modifier: Modifier = Modifier) {
    val pickPostImage = rememberImagePicker { state.eventSink(ComposerEvent.ImagePicked(it)) }
    val pickPhoto = rememberImagePicker { state.eventSink(ComposerEvent.InsertPhoto(it)) }
    // System back (and the predictive-back gesture) asks before throwing a draft away, same as Close.
    @OptIn(ExperimentalComposeUiApi::class)
    @Suppress("DEPRECATION")
    BackHandler(enabled = state.guardsBack && !state.confirmDiscard) { state.eventSink(ComposerEvent.Close) }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(state.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = { state.eventSink(ComposerEvent.Close) }) { Icon(Icons.Filled.Close, "Close") }
                },
                actions = {
                    if (state.isSubmitting) {
                        LoadingIndicator(Modifier.padding(end = Dimens.space12).size(36.dp))
                    } else {
                        Button(
                            onClick = { state.eventSink(ComposerEvent.Submit) },
                            enabled = state.canSubmit,
                            modifier = Modifier.padding(end = Dimens.space8),
                        ) { Text(state.submitLabel) }
                    }
                },
            )
        },
        bottomBar = {
            if (state.hasBody) {
                Column(Modifier.imePadding()) {
                    state.mentions?.let { mentions ->
                        HorizontalDivider()
                        MentionSuggestionRow(mentions) { state.eventSink(ComposerEvent.CompleteMention(it)) }
                    }
                    HorizontalDivider()
                    MarkdownBar(
                        enabled = !state.isSubmitting && !state.showPreview,
                        isUploadingPhoto = state.isUploadingPhoto,
                        onPhoto = pickPhoto,
                    ) { state.eventSink(ComposerEvent.Format(it)) }
                }
            }
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = Dimens.contentMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Dimens.pagePadding),
            ) {
                when (val mode = state.mode) {
                    is ComposerScreen.Reply -> ReplyContext(mode.parentAuthor, mode.context)
                    is ComposerScreen.NewPost, is ComposerScreen.Crosspost -> state.post?.let {
                        PostFieldsEditor(it, enabled = !state.isSubmitting, onPickImage = pickPostImage, onEvent = state.eventSink)
                    }
                    is ComposerScreen.Edit -> Unit
                }
                BodyEditor(state)
            }
        }
    }

    state.error?.let { message ->
        AlertDialog(
            onDismissRequest = { state.eventSink(ComposerEvent.DismissError) },
            title = { Text("Couldn't send") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { state.eventSink(ComposerEvent.Submit) }) { Text("Retry") } },
            dismissButton = { TextButton(onClick = { state.eventSink(ComposerEvent.DismissError) }) { Text("Cancel") } },
        )
    }
    state.uploadError?.let { message ->
        AlertDialog(
            onDismissRequest = { state.eventSink(ComposerEvent.DismissUploadError) },
            title = { Text("Couldn't upload image") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { state.eventSink(ComposerEvent.DismissUploadError) }) { Text("OK") } },
        )
    }
    if (state.confirmDiscard) {
        AlertDialog(
            onDismissRequest = { state.eventSink(ComposerEvent.KeepEditing) },
            title = { Text("Discard this draft?") },
            confirmButton = { TextButton(onClick = { state.eventSink(ComposerEvent.ConfirmDiscard) }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { state.eventSink(ComposerEvent.KeepEditing) }) { Text("Keep editing") } },
        )
    }
}
