package com.jassycliq.orbit.feature.composer

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jassycliq.orbit.core.designsystem.components.MarkdownText
import com.jassycliq.orbit.core.designsystem.components.OrbitBottomSheet
import com.jassycliq.orbit.core.designsystem.components.OrbitButton
import com.jassycliq.orbit.core.designsystem.components.OrbitChoiceGroup
import com.jassycliq.orbit.core.designsystem.components.OrbitFilterChip
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitListItem
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingIndicator
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingSize
import com.jassycliq.orbit.core.designsystem.components.OrbitOutlinedButton
import com.jassycliq.orbit.core.designsystem.components.OrbitSuggestionChip
import com.jassycliq.orbit.core.designsystem.components.OrbitTextButton
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.components.OrbitTextFieldStyle
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_back
import com.jassycliq.orbit.core.designsystem.resources.action_retry
import com.jassycliq.orbit.core.designsystem.resources.nsfw
import com.jassycliq.orbit.core.designsystem.resources.preview
import com.jassycliq.orbit.core.designsystem.resources.selected
import com.jassycliq.orbit.core.designsystem.resources.spoiler
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.FlairTemplate
import com.jassycliq.orbit.core.model.MarkdownAction
import com.jassycliq.orbit.core.model.MentionKind
import com.jassycliq.orbit.core.model.PostFlair
import com.jassycliq.orbit.core.model.PostKind
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.feature.composer.resources.Res
import com.jassycliq.orbit.feature.composer.resources.composer_add_photo
import com.jassycliq.orbit.feature.composer.resources.composer_change
import com.jassycliq.orbit.feature.composer.resources.composer_char_count
import com.jassycliq.orbit.feature.composer.resources.composer_choose_image
import com.jassycliq.orbit.feature.composer.resources.composer_crosspost_to
import com.jassycliq.orbit.feature.composer.resources.composer_crossposting_from
import com.jassycliq.orbit.feature.composer.resources.composer_flair
import com.jassycliq.orbit.feature.composer.resources.composer_flair_editable
import com.jassycliq.orbit.feature.composer.resources.composer_flair_required
import com.jassycliq.orbit.feature.composer.resources.composer_flair_text
import com.jassycliq.orbit.feature.composer.resources.composer_link
import com.jassycliq.orbit.feature.composer.resources.composer_members
import com.jassycliq.orbit.feature.composer.resources.composer_no_flair
import com.jassycliq.orbit.feature.composer.resources.composer_no_text
import com.jassycliq.orbit.feature.composer.resources.composer_nothing_to_preview
import com.jassycliq.orbit.feature.composer.resources.composer_post_flair
import com.jassycliq.orbit.feature.composer.resources.composer_remove_image
import com.jassycliq.orbit.feature.composer.resources.composer_selected_image
import com.jassycliq.orbit.feature.composer.resources.composer_subreddit
import com.jassycliq.orbit.feature.composer.resources.composer_text_optional
import com.jassycliq.orbit.feature.composer.resources.composer_title
import com.jassycliq.orbit.feature.composer.resources.composer_uploaded
import com.jassycliq.orbit.feature.composer.resources.composer_uploading_to_imgur
import com.jassycliq.orbit.feature.composer.resources.composer_use_flair
import com.jassycliq.orbit.feature.composer.resources.composer_write
import com.jassycliq.orbit.feature.composer.resources.composer_write_something
import com.jassycliq.orbit.feature.composer.resources.markdown_link
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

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
fun PostFieldsEditor(
    fields: PostFields,
    enabled: Boolean,
    onPickImage: () -> Unit,
    onEvent: (ComposerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(bottom = Dimens.space12), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        fields.crosspost?.let { source ->
            ReplyContext(author = stringResource(Res.string.composer_crossposting_from, source.subreddit, source.author), context = source.title)
        }
        OrbitTextField(
            value = fields.subreddit,
            onValueChange = { onEvent(ComposerEvent.SubredditChanged(it)) },
            label = stringResource(if (fields.crosspost != null) Res.string.composer_crosspost_to else Res.string.composer_subreddit),
            prefix = "r/",
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        if (fields.subredditSuggestions.isNotEmpty()) {
            SubredditSuggestions(fields.subredditSuggestions) { onEvent(ComposerEvent.PickSubreddit(it)) }
        }
        if (fields.crosspost == null) {
            OrbitChoiceGroup(
                options = PostKind.selectable,
                selected = fields.kind,
                label = { it.name },
                onSelect = { onEvent(ComposerEvent.KindChanged(it)) },
                enabled = enabled,
            )
        }
        OrbitTextField(
            value = fields.title,
            onValueChange = { onEvent(ComposerEvent.TitleChanged(it)) },
            label = stringResource(Res.string.composer_title),
            supportingText = stringResource(Res.string.composer_char_count, fields.title.length, PostSubmission.MAX_TITLE),
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        when (fields.kind) {
            PostKind.Link -> OrbitTextField(
                value = fields.url,
                onValueChange = { onEvent(ComposerEvent.UrlChanged(it)) },
                label = stringResource(Res.string.composer_link),
                placeholder = "https://",
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            PostKind.Image -> ImagePostField(fields.image, enabled, onPickImage, onEvent)
            PostKind.Text, PostKind.Crosspost -> Unit
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            FlairChip(fields.flair, enabled) { onEvent(ComposerEvent.SelectFlair(it)) }
            OrbitFilterChip(
                label = stringResource(DsRes.string.nsfw),
                selected = fields.isNsfw,
                onClick = { onEvent(ComposerEvent.ToggleNsfw) },
                enabled = enabled,
                showCheck = true,
            )
            OrbitFilterChip(
                label = stringResource(DsRes.string.spoiler),
                selected = fields.isSpoiler,
                onClick = { onEvent(ComposerEvent.ToggleSpoiler) },
                enabled = enabled,
                showCheck = true,
            )
        }
        fields.problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}

/** Subreddit autocomplete under the field: icon, name and member count. */
@Composable
fun SubredditSuggestions(items: List<Suggestion>, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = Dimens.space4)) {
            items.forEach { item ->
                OrbitListItem(
                    headline = "r/${item.name}",
                    supporting = item.memberCount?.let { count -> pluralStringResource(Res.plurals.composer_members, count, compactCount(count)) },
                    leading = { SuggestionIcon(item, MentionKind.Subreddit) },
                    transparent = true,
                    onClick = { onPick(item.name) },
                )
            }
        }
    }
}

/** Inline r/ u/ autocomplete, docked above the markdown bar while a mention is being typed. */
@Composable
fun MentionSuggestionRow(mentions: MentionSuggestions, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Dimens.space8, vertical = Dimens.space4),
        horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
    ) {
        items(mentions.items, key = { it.name }) { item ->
            OrbitSuggestionChip(
                label = mentions.kind.prefix + item.name,
                onClick = { onPick(item.name) },
                icon = { SuggestionIcon(item, mentions.kind, size = 18.dp) },
            )
        }
    }
}

@Composable
private fun SuggestionIcon(item: Suggestion, kind: MentionKind, size: Dp = 32.dp) {
    if (item.iconUrl != null) {
        AsyncImage(
            model = item.iconUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(CircleShape),
        )
    } else {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(size)) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    kind.prefix.first().toString(),
                    style = if (size < 24.dp) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

/** Image posts: pick from the device, preview, and the Imgur upload's progress or error. */
@Composable
fun ImagePostField(
    image: ImageAttachment?,
    enabled: Boolean,
    onPickImage: () -> Unit,
    onEvent: (ComposerEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (image == null) {
        OrbitOutlinedButton(onClick = onPickImage, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 120.dp)) {
            Icon(PhotoIcon, null)
            Spacer(Modifier.width(Dimens.space8))
            Text(stringResource(Res.string.composer_choose_image))
        }
        return
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Box(contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = image.preview,
                    contentDescription = stringResource(Res.string.composer_selected_image),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.large),
                )
                if (image.status == UploadStatus.Uploading) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                        content = { OrbitLoadingIndicator(Modifier.padding(Dimens.space8)) },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = Dimens.space12, end = Dimens.space4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(vertical = Dimens.space8)) {
                    Text(image.label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val (status, color) = when (val s = image.status) {
                        UploadStatus.Uploading -> stringResource(Res.string.composer_uploading_to_imgur) to MaterialTheme.colorScheme.onSurfaceVariant
                        is UploadStatus.Uploaded -> stringResource(Res.string.composer_uploaded) to MaterialTheme.colorScheme.primary
                        is UploadStatus.Failed -> s.message to MaterialTheme.colorScheme.error
                    }
                    Text(status, style = MaterialTheme.typography.bodySmall, color = color)
                }
                if (image.status is UploadStatus.Failed) {
                    OrbitTextButton(
                        onClick = { onEvent(ComposerEvent.RetryImageUpload) },
                        enabled = enabled,
                        content = { Text(stringResource(DsRes.string.action_retry)) },
                    )
                }
                OrbitTextButton(onClick = onPickImage, enabled = enabled, content = { Text(stringResource(Res.string.composer_change)) })
                OrbitIconButton(
                    onClick = { onEvent(ComposerEvent.RemoveImage) },
                    enabled = enabled,
                    content = { Icon(Icons.Filled.Close, stringResource(Res.string.composer_remove_image)) },
                )
            }
        }
    }
}

/** "Flair" chip that opens the subreddit's templates. Hidden when the subreddit has no flair. */
@Composable
fun FlairChip(picker: FlairPicker, enabled: Boolean, modifier: Modifier = Modifier, onSelect: (PostFlair?) -> Unit) {
    if (picker.templates.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    OrbitFilterChip(
        label = picker.selected?.text?.ifBlank { null } ?: stringResource(if (picker.isRequired) Res.string.composer_flair_required else Res.string.composer_flair),
        selected = picker.selected != null,
        onClick = { open = true },
        trailingIcon = Icons.Filled.ArrowDropDown,
        enabled = enabled,
        modifier = modifier,
    )
    if (open) {
        FlairSheet(picker, onDismiss = { open = false }) {
            onSelect(it)
            open = false
        }
    }
}

@Composable
private fun FlairSheet(picker: FlairPicker, onDismiss: () -> Unit, onSelect: (PostFlair?) -> Unit) {
    // An editable template is picked first, then its text can be changed before confirming.
    var editing by remember { mutableStateOf<FlairTemplate?>(null) }
    var editText by remember { mutableStateOf("") }
    OrbitBottomSheet(onDismiss = onDismiss, title = stringResource(Res.string.composer_post_flair)) {
        val current = editing
        if (current != null) {
            Column(Modifier.padding(Dimens.pagePadding), verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                FlairLabel(current, current.text)
                OrbitTextField(
                    value = editText,
                    onValueChange = { editText = it.take(MAX_FLAIR_TEXT) },
                    label = stringResource(Res.string.composer_flair_text),
                    supportingText = stringResource(Res.string.composer_char_count, editText.length, MAX_FLAIR_TEXT),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OrbitTextButton(onClick = { editing = null }, content = { Text(stringResource(DsRes.string.action_back)) })
                    OrbitButton(
                        onClick = { onSelect(PostFlair(current.id, editText.ifBlank { current.text })) },
                        content = { Text(stringResource(Res.string.composer_use_flair)) },
                    )
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxWidth()) {
                if (!picker.isRequired) {
                    item(key = "none") {
                        OrbitListItem(
                            headline = stringResource(Res.string.composer_no_flair),
                            trailing = if (picker.selected == null) ({ Icon(Icons.Filled.Check, stringResource(DsRes.string.selected)) }) else null,
                            onClick = { onSelect(null) },
                        )
                    }
                }
                items(picker.templates, key = { it.id }) { template ->
                    val selected = picker.selected?.templateId == template.id
                    OrbitListItem(
                        headline = { FlairLabel(template, if (selected) picker.selected!!.text else template.text) },
                        supporting = if (template.isEditable) ({ Text(stringResource(Res.string.composer_flair_editable)) }) else null,
                        trailing = if (selected) ({ Icon(Icons.Filled.Check, stringResource(DsRes.string.selected)) }) else null,
                        onClick = {
                            if (template.isEditable) {
                                editText = if (selected) picker.selected!!.text else template.text
                                editing = template
                            } else {
                                onSelect(PostFlair(template.id, template.text))
                            }
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(Dimens.space24))
    }
}

/** A flair rendered as the subreddit styles it: its background color, light or dark text. */
@Composable
private fun FlairLabel(template: FlairTemplate, text: String) {
    val background = template.backgroundRgb?.let { Color(0xFF000000 or it.toLong()) }
    val content = when {
        background == null -> MaterialTheme.colorScheme.onSecondaryContainer
        template.darkText -> Color.Black
        else -> Color.White
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = background ?: MaterialTheme.colorScheme.secondaryContainer,
        contentColor = content,
    ) {
        Text(
            text.ifBlank { stringResource(Res.string.composer_no_text) },
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = Dimens.space8, vertical = Dimens.space4),
        )
    }
}

private const val MAX_FLAIR_TEXT = 64

/** The markdown body with a Write / Preview switch. Link posts have no body. */
@Composable
fun BodyEditor(state: ComposerState, modifier: Modifier = Modifier) {
    if (!state.hasBody) return
    val uriHandler = LocalUriHandler.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        OrbitChoiceGroup(
            options = listOf(false, true),
            selected = state.showPreview,
            label = { preview -> stringResource(if (preview) DsRes.string.preview else Res.string.composer_write) },
            onSelect = { state.eventSink(ComposerEvent.ShowPreview(it)) },
            fillWidth = false,
        )
        if (state.showPreview) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
            ) {
                if (state.body.text.isBlank()) {
                    Text(stringResource(Res.string.composer_nothing_to_preview), Modifier.padding(Dimens.space12), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            OrbitTextField(
                value = state.body,
                onValueChange = { state.eventSink(ComposerEvent.BodyChanged(it)) },
                style = OrbitTextFieldStyle.Borderless,
                placeholder = stringResource(if (state.post != null) Res.string.composer_text_optional else Res.string.composer_write_something),
                enabled = !state.isSubmitting,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp),
            )
        }
    }
}

/**
 * Apollo's formatting bar: photo (uploaded to Imgur and linked at the caret) first, then the common
 * actions, the rest a scroll away.
 */
@Composable
fun MarkdownBar(
    enabled: Boolean,
    isUploadingPhoto: Boolean,
    onPhoto: () -> Unit,
    modifier: Modifier = Modifier,
    onAction: (MarkdownAction) -> Unit,
) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isUploadingPhoto) {
            OrbitLoadingIndicator(Modifier.padding(horizontal = Dimens.space8), size = OrbitLoadingSize.Icon)
        } else {
            OrbitIconButton(onClick = onPhoto, enabled = enabled, content = { Icon(PhotoIcon, stringResource(Res.string.composer_add_photo)) })
        }
        val linkLabel = stringResource(Res.string.markdown_link)
        MarkdownAction.entries.forEach { action ->
            val label = action.label()
            OrbitTextButton(
                onClick = { onAction(action) },
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = label },
                content = { Text(barLabel(action, linkLabel), style = MaterialTheme.typography.titleSmall) },
            )
        }
    }
}

/** Material's "image" glyph; material-icons-core doesn't ship it. */
private val PhotoIcon: ImageVector by lazy {
    // not-ui-text: vector name
    ImageVector.Builder(name = "Photo", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = addPathNodes(
                "M21,19V5c0,-1.1 -0.9,-2 -2,-2H5c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2z" +
                    "M8.5,13.5l2.5,3.01L14.5,12l4.5,6H5l3.5,-4.5z",
            ),
            fill = SolidColor(Color.Black),
        )
        .build()
}

/** The button face; [linkLabel] is the localized word shown for [MarkdownAction.Link]. */
private fun barLabel(action: MarkdownAction, linkLabel: String) = buildAnnotatedString {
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
        MarkdownAction.SubredditMention -> append("r/")
        MarkdownAction.UserMention -> append("u/")
        MarkdownAction.Link -> append(linkLabel)
    }
}
