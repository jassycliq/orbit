package com.jassycliq.orbit.feature.composer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import com.jassycliq.orbit.core.designsystem.components.OrbitAlertDialog
import com.jassycliq.orbit.core.designsystem.components.OrbitButton
import com.jassycliq.orbit.core.designsystem.components.OrbitDivider
import com.jassycliq.orbit.core.designsystem.components.OrbitNavigation
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.scaffoldPadding
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_cancel
import com.jassycliq.orbit.core.designsystem.resources.action_discard
import com.jassycliq.orbit.core.designsystem.resources.action_ok
import com.jassycliq.orbit.core.designsystem.resources.action_retry
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.feature.composer.resources.Res
import com.jassycliq.orbit.feature.composer.resources.composer_discard_title
import com.jassycliq.orbit.feature.composer.resources.composer_keep_editing
import com.jassycliq.orbit.feature.composer.resources.composer_send_failed
import com.jassycliq.orbit.feature.composer.resources.composer_upload_failed_title
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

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
    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            OrbitTopBar(
                title = state.title,
                navigation = OrbitNavigation.Close,
                onNavigate = { state.eventSink(ComposerEvent.Close) },
                actions = {
                    OrbitButton(
                        onClick = { state.eventSink(ComposerEvent.Submit) },
                        enabled = state.canSubmit || state.isSubmitting,
                        loading = state.isSubmitting,
                        modifier = Modifier.padding(end = Dimens.space8),
                        content = { Text(state.submitLabel) },
                    )
                },
            )
        },
        bottomBar = {
            if (state.hasBody) {
                Column(Modifier.imePadding()) {
                    state.mentions?.let { mentions ->
                        OrbitDivider()
                        MentionSuggestionRow(mentions) { state.eventSink(ComposerEvent.CompleteMention(it)) }
                    }
                    OrbitDivider()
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
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).scaffoldPadding(padding),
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
        OrbitAlertDialog(
            title = stringResource(Res.string.composer_send_failed),
            message = message,
            confirmLabel = stringResource(DsRes.string.action_retry),
            onConfirm = { state.eventSink(ComposerEvent.Submit) },
            dismissLabel = stringResource(DsRes.string.action_cancel),
            onDismiss = { state.eventSink(ComposerEvent.DismissError) },
        )
    }
    state.uploadError?.let { message ->
        OrbitAlertDialog(
            title = stringResource(Res.string.composer_upload_failed_title),
            message = message,
            confirmLabel = stringResource(DsRes.string.action_ok),
            onConfirm = { state.eventSink(ComposerEvent.DismissUploadError) },
            onDismiss = { state.eventSink(ComposerEvent.DismissUploadError) },
        )
    }
    if (state.confirmDiscard) {
        OrbitAlertDialog(
            title = stringResource(Res.string.composer_discard_title),
            confirmLabel = stringResource(DsRes.string.action_discard),
            onConfirm = { state.eventSink(ComposerEvent.ConfirmDiscard) },
            dismissLabel = stringResource(Res.string.composer_keep_editing),
            onDismiss = { state.eventSink(ComposerEvent.KeepEditing) },
            destructive = true,
        )
    }
}
