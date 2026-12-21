package com.jassycliq.orbit.feature.composer

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.MarkdownText
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.MarkdownAction
import com.jassycliq.orbit.core.model.PostKind

/** The parent comment or post, collapsed to a few blocks until tapped. */
@Composable
fun ReplyContext(author: String, context: String, modifier: Modifier = Modifier) {
    if (context.isBlank()) return
    var expanded by remember { mutableStateOf(false) }
    Surface(
        onClick = { expanded = !expanded },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth().padding(bottom = Dimens.space12),
    ) {
        Column(Modifier.padding(Dimens.space12), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
            Text(author, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            MarkdownText(
                context,
                style = MaterialTheme.typography.bodySmall,
                maxBlocks = if (expanded) Int.MAX_VALUE else 3,
                onLinkClick = { expanded = !expanded },
            )
        }
    }
}

@Composable
fun PostFieldsEditor(fields: PostFields, enabled: Boolean, onEvent: (ComposerEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(bottom = Dimens.space12), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        OutlinedTextField(
            value = fields.subreddit,
            onValueChange = { onEvent(ComposerEvent.SubredditChanged(it)) },
            label = { Text("Subreddit") },
            prefix = { Text("r/") },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            PostKind.entries.forEachIndexed { index, kind ->
                SegmentedButton(
                    selected = fields.kind == kind,
                    onClick = { onEvent(ComposerEvent.KindChanged(kind)) },
                    shape = SegmentedButtonDefaults.itemShape(index, PostKind.entries.size),
                    enabled = enabled,
                ) { Text(kind.name) }
            }
        }
        OutlinedTextField(
            value = fields.title,
            onValueChange = { onEvent(ComposerEvent.TitleChanged(it)) },
            label = { Text("Title") },
            supportingText = { Text("${fields.title.length}/300") },
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        if (fields.kind == PostKind.Link) {
            OutlinedTextField(
                value = fields.url,
                onValueChange = { onEvent(ComposerEvent.UrlChanged(it)) },
                label = { Text("Link") },
                placeholder = { Text("https://") },
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            FilterChip(
                selected = fields.isNsfw,
                onClick = { onEvent(ComposerEvent.ToggleNsfw) },
                label = { Text("NSFW") },
                leadingIcon = if (fields.isNsfw) ({ Icon(Icons.Filled.Check, null) }) else null,
                enabled = enabled,
            )
            FilterChip(
                selected = fields.isSpoiler,
                onClick = { onEvent(ComposerEvent.ToggleSpoiler) },
                label = { Text("Spoiler") },
                leadingIcon = if (fields.isSpoiler) ({ Icon(Icons.Filled.Check, null) }) else null,
                enabled = enabled,
            )
        }
        fields.problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}

/** The markdown body with a Write / Preview switch. Link posts have no body. */
@Composable
fun BodyEditor(state: ComposerState, modifier: Modifier = Modifier) {
    if (state.post?.kind == PostKind.Link) return
    val uriHandler = LocalUriHandler.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        SingleChoiceSegmentedButtonRow {
            listOf("Write" to false, "Preview" to true).forEachIndexed { index, (label, preview) ->
                SegmentedButton(
                    selected = state.showPreview == preview,
                    onClick = { state.eventSink(ComposerEvent.ShowPreview(preview)) },
                    shape = SegmentedButtonDefaults.itemShape(index, 2),
                ) { Text(label) }
            }
        }
        if (state.showPreview) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
            ) {
                if (state.body.text.isBlank()) {
                    Text("Nothing to preview", Modifier.padding(Dimens.space12), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    MarkdownText(
                        state.body.text,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(Dimens.space12),
                        onLinkClick = { uriHandler.openUri(it) },
                    )
                }
            }
        } else {
            TextField(
                value = state.body,
                onValueChange = { state.eventSink(ComposerEvent.BodyChanged(it)) },
                placeholder = { Text(if (state.post != null) "Text (optional)" else "Write something…") },
                enabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp),
            )
        }
    }
}

/** Apollo's formatting bar: the common actions first, the rest a scroll away. */
@Composable
fun MarkdownBar(enabled: Boolean, modifier: Modifier = Modifier, onAction: (MarkdownAction) -> Unit) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Dimens.space4),
    ) {
        MarkdownAction.entries.forEach { action ->
            TextButton(
                onClick = { onAction(action) },
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = action.label },
            ) {
                Text(barLabel(action), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

private fun barLabel(action: MarkdownAction) = buildAnnotatedString {
    when (action) {
        MarkdownAction.Bold -> withStyle(SpanStyle(fontWeight = FontWeight.Black)) { append("B") }
        MarkdownAction.Italic -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append("I") }
        MarkdownAction.Strikethrough -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append("S") }
        MarkdownAction.Superscript -> append("x²")
        MarkdownAction.InlineCode -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append("</>") }
        MarkdownAction.CodeBlock -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append("{ }") }
        MarkdownAction.Spoiler -> append(">!<")
        MarkdownAction.Heading -> withStyle(SpanStyle(fontWeight = FontWeight.Black)) { append("H") }
        MarkdownAction.Quote -> append("❝")
        MarkdownAction.BulletList -> append("•≡")
        MarkdownAction.NumberedList -> append("1.≡")
        else -> append(action.label)
    }
}
