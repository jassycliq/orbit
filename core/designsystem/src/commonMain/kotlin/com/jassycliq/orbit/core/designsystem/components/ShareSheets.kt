package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.designsystem.resources.share_image_include_parents
import com.jassycliq.orbit.core.designsystem.resources.share_image_include_post
import com.jassycliq.orbit.core.designsystem.resources.share_image_include_replies
import com.jassycliq.orbit.core.designsystem.resources.share_image_fewer_replies
import com.jassycliq.orbit.core.designsystem.resources.share_image_more_replies
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_cancel
import com.jassycliq.orbit.core.designsystem.resources.action_copy_link
import com.jassycliq.orbit.core.designsystem.resources.action_copy_text
import com.jassycliq.orbit.core.designsystem.resources.action_share
import com.jassycliq.orbit.core.designsystem.resources.action_share_comment_link
import com.jassycliq.orbit.core.designsystem.resources.action_share_content_link
import com.jassycliq.orbit.core.designsystem.resources.action_share_link
import com.jassycliq.orbit.core.designsystem.resources.action_share_text
import com.jassycliq.orbit.core.designsystem.resources.comment_count
import com.jassycliq.orbit.core.designsystem.resources.report_reason_harassment
import com.jassycliq.orbit.core.designsystem.resources.report_reason_hate
import com.jassycliq.orbit.core.designsystem.resources.report_reason_label
import com.jassycliq.orbit.core.designsystem.resources.report_reason_misinformation
import com.jassycliq.orbit.core.designsystem.resources.report_reason_rules
import com.jassycliq.orbit.core.designsystem.resources.report_reason_spam
import com.jassycliq.orbit.core.designsystem.resources.report_title
import com.jassycliq.orbit.core.designsystem.resources.select_text_title
import com.jassycliq.orbit.core.designsystem.resources.share_image_title
import com.jassycliq.orbit.core.designsystem.resources.share_image_watermark
import com.jassycliq.orbit.core.designsystem.resources.share_image_watermark_text
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.core.model.previewImageUrl
import com.jassycliq.orbit.core.model.relativeAge
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What Share can send for one post or comment (Apollo's share submenu). [link] is the item's own page,
 * [contentLink] what a link post points at, [text] the self text or comment body. Null parts aren't offered.
 */
data class ShareContent(
    val link: String?,
    val contentLink: String? = null,
    val text: String? = null,
    /** The link is a comment's ("Share comment link"), not a post's. */
    val isComment: Boolean = false,
)

/** A post's share options: its page, what a link post points at, and its self text. */
fun Post.shareContent(): ShareContent = ShareContent(
    link = webUrl,
    contentLink = url.takeIf { !isSelf && it.isNotBlank() && it != webUrl },
    text = selfText.takeIf { it.isNotBlank() },
)

/** A comment's share options: its permalink (when the source sent one) and its text. */
fun CommentNode.Comment.shareContent(): ShareContent =
    ShareContent(link = webUrl, text = body.takeIf { it.isNotBlank() }, isComment = true)

/**
 * Apollo's Share submenu: share or copy the link, the content link and the text. [onCopied] runs after a
 * copy (or a desktop "share", which copies), so the screen can confirm it.
 */
@Composable
fun ShareSheet(content: ShareContent, onDismiss: () -> Unit, onCopied: () -> Unit, title: String? = null) {
    val share = rememberShareText()
    val copy = rememberCopyText()
    fun shared(text: String) {
        if (share(text)) onCopied()
    }
    fun copied(text: String) {
        copy(text)
        onCopied()
    }
    ActionSheet(
        title = title ?: stringResource(Res.string.action_share),
        onDismiss = onDismiss,
        actions = buildList {
            content.link?.let { link ->
                val label = if (content.isComment) Res.string.action_share_comment_link else Res.string.action_share_link
                add(SheetAction(stringResource(label), Icons.Filled.Share) { shared(link) })
            }
            content.contentLink?.let { add(SheetAction(stringResource(Res.string.action_share_content_link), Icons.AutoMirrored.Filled.Send) { shared(it) }) }
            content.text?.let { add(SheetAction(stringResource(Res.string.action_share_text), Icons.AutoMirrored.Filled.Send) { shared(it) }) }
            content.link?.let { add(SheetAction(stringResource(Res.string.action_copy_link), Icons.Filled.Edit) { copied(it) }) }
            content.text?.let { add(SheetAction(stringResource(Res.string.action_copy_text), Icons.Filled.Edit) { copied(it) }) }
        },
    )
}

/** Apollo's Select Text: the raw text in a sheet where any part can be selected and copied. */
@Composable
fun SelectTextSheet(text: String, onDismiss: () -> Unit) {
    OrbitBottomSheet(onDismiss = onDismiss, title = stringResource(Res.string.select_text_title)) {
        SelectionContainer(
            Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8),
            content = { Text(text, style = MaterialTheme.typography.bodyLarge) },
        )
    }
}

/**
 * Report to the moderators: pick a common reason or write one. [onReport] gets the reason; the dialog
 * closes right away and the screen confirms once the source took it.
 */
@Composable
fun ReportDialog(onReport: (String) -> Unit, onDismiss: () -> Unit) {
    var reason by rememberSaveable { mutableStateOf("") }
    val presets = listOf(
        stringResource(Res.string.report_reason_spam),
        stringResource(Res.string.report_reason_harassment),
        stringResource(Res.string.report_reason_hate),
        stringResource(Res.string.report_reason_misinformation),
        stringResource(Res.string.report_reason_rules),
    )
    OrbitAlertDialog(
        title = stringResource(Res.string.report_title),
        confirmLabel = stringResource(Res.string.report_title),
        onConfirm = { onReport(reason.trim()) },
        onDismiss = onDismiss,
        dismissLabel = stringResource(Res.string.action_cancel),
        confirmEnabled = reason.isNotBlank(),
        destructive = true,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
                content = { presets.forEach { preset -> OrbitFilterChip(label = preset, selected = reason == preset, onClick = { reason = preset }) } },
            )
            OrbitTextField(value = reason, onValueChange = { reason = it }, label = stringResource(Res.string.report_reason_label), modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * What a comment's Share as Image includes around the comment itself: the post, the parent comments, and
 * [replyDepth] levels of replies. As an offer ([ShareAsImageSheet]'s `offerParts`), [replyDepth] is the most
 * levels there are.
 */
data class ShareImageParts(val post: Boolean = false, val parents: Boolean = false, val replyDepth: Int = 0)

/**
 * Apollo's Share as Image: a preview of [card] with a Watermark option and a Share button. Share renders
 * the card's own composable (recorded into a graphics layer, not a screenshot: the whole card, even the
 * part scrolled out of the preview) into a PNG and hands it to [rememberShareImage]; [onCopied] runs when
 * the platform copied it instead (desktop). For a comment, [offerParts] adds switches for the post, the
 * parent comments and the replies, which [card] gets as [ShareImageParts].
 */
@Composable
fun ShareAsImageSheet(
    onDismiss: () -> Unit,
    onCopied: () -> Unit,
    onFailed: () -> Unit,
    offerParts: ShareImageParts = ShareImageParts(),
    card: @Composable (ShareImageParts) -> Unit,
) {
    var watermark by rememberSaveable { mutableStateOf(true) }
    var withPost by rememberSaveable { mutableStateOf(false) }
    var withParents by rememberSaveable { mutableStateOf(false) }
    var replyDepth by rememberSaveable { mutableStateOf(0) }
    val parts = ShareImageParts(post = withPost, parents = withParents, replyDepth = replyDepth)
    var busy by remember { mutableStateOf(false) }
    val layer = rememberGraphicsLayer()
    val shareImage = rememberShareImage()
    // UI-only work (capture and hand-off) that ends with the sheet; nothing here outlives the screen.
    val scope = rememberCoroutineScope()
    // Opens fully expanded so the switches and the Share button are in view under the preview.
    OrbitBottomSheet(onDismiss = onDismiss, title = stringResource(Res.string.share_image_title), fullHeight = true) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .padding(horizontal = Dimens.pagePadding)
                .clip(MaterialTheme.shapes.large)
                .verticalScroll(rememberScrollState()),
        ) {
            // Recorded at the card's full size, so the scroll container's clip doesn't crop the image.
            Box(
                Modifier.drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                },
                content = { ShareImageFrame(watermark, content = { card(parts) }) },
            )
        }
        if (offerParts.post) SwitchItem(stringResource(Res.string.share_image_include_post), withPost) { withPost = it }
        if (offerParts.parents) SwitchItem(stringResource(Res.string.share_image_include_parents), withParents) { withParents = it }
        if (offerParts.replyDepth > 0) {
            OrbitListItem(
                headline = stringResource(Res.string.share_image_include_replies),
                transparent = true,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OrbitIconButton(
                            onClick = { replyDepth = (replyDepth - 1).coerceAtLeast(0) },
                            enabled = replyDepth > 0,
                            content = { StepGlyph(MINUS, stringResource(Res.string.share_image_fewer_replies)) },
                        )
                        Text(replyDepth.toString(), style = MaterialTheme.typography.titleMedium)
                        OrbitIconButton(
                            onClick = { replyDepth = (replyDepth + 1).coerceAtMost(offerParts.replyDepth) },
                            enabled = replyDepth < offerParts.replyDepth,
                            content = { StepGlyph(PLUS, stringResource(Res.string.share_image_more_replies)) },
                        )
                    }
                },
            )
        }
        OrbitListItem(
            headline = stringResource(Res.string.share_image_watermark),
            transparent = true,
            trailing = { OrbitSwitch(checked = watermark, onCheckedChange = { watermark = it }) },
            onClick = { watermark = !watermark },
        )
        OrbitButton(
            onClick = {
                busy = true
                scope.launch {
                    val image: ImageBitmap = layer.toImageBitmap()
                    when (shareImage(image)) {
                        ShareImageResult.Shared -> onDismiss()
                        ShareImageResult.Copied -> {
                            onCopied()
                            onDismiss()
                        }
                        ShareImageResult.Failed -> onFailed()
                    }
                    busy = false
                }
            },
            loading = busy,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8),
            content = { Text(stringResource(Res.string.action_share)) },
        )
    }
}

private const val MINUS = "\u2212" // not-ui-text: stepper glyph
private const val PLUS = "+" // not-ui-text: stepper glyph

/** A − or + drawn as text (the core icon set has no minus), read out as [label]. */
@Composable
private fun StepGlyph(glyph: String, label: String) {
    Text(glyph, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { contentDescription = label })
}

@Composable
private fun SwitchItem(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    OrbitListItem(
        headline = label,
        transparent = true,
        trailing = { OrbitSwitch(checked = checked, onCheckedChange = onChange) },
        onClick = { onChange(!checked) },
    )
}

/** The card behind a shared image: an opaque surface (the PNG has no transparent corners showing through). */
@Composable
private fun ShareImageFrame(watermark: Boolean, content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.space16), verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            content()
            if (watermark) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        stringResource(Res.string.share_image_watermark_text),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** A post as Share as Image draws it: community, author and age, the title, its image and self text, score. */
@OptIn(ExperimentalTime::class)
@Composable
fun SharePostCard(post: Post) {
    val now = Clock.System.now().epochSeconds
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
        Text(
            "r/${post.subreddit} · u/${post.author} · ${relativeAge(post.createdUtcSeconds, now)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(post.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        post.media.previewImageUrl()?.let { url ->
            RemoteImage(
                url = url,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(MaterialTheme.shapes.medium),
            )
        }
        if (post.selfText.isNotBlank()) {
            MarkdownText(post.selfText, style = MaterialTheme.typography.bodyMedium, onLinkClick = {})
        }
        ScoreLine(post.score, pluralStringResource(Res.plurals.comment_count, post.commentCount, compactCount(post.commentCount)))
    }
}

/**
 * Comments as Share as Image draws them: [post] on top when given, then each comment indented by its depth
 * with Orbit's thread rail colors, [focusedId] (the one being shared) in full emphasis.
 */
@Composable
fun ShareCommentCard(comments: List<CommentNode.Comment>, focusedId: String, post: Post?) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
        if (post != null) {
            SharePostCard(post)
            OrbitDivider()
        }
        val base = comments.minOfOrNull { it.depth } ?: 0
        comments.forEach { comment ->
            ShareCommentRow(comment, depth = comment.depth - base, focused = comment.id == focusedId)
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun ShareCommentRow(comment: CommentNode.Comment, depth: Int, focused: Boolean) {
    val now = Clock.System.now().epochSeconds
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        repeat(depth) { level ->
            Box(Modifier.padding(end = Dimens.space8).width(2.dp).fillMaxHeight().background(OrbitColors.rail(level + 1)))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
            Text(
                "u/${comment.author} · ${compactCount(comment.score)} · ${relativeAge(comment.createdUtcSeconds, now)}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (focused) FontWeight.Bold else FontWeight.SemiBold,
                color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            MarkdownText(comment.body, style = if (focused) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium, onLinkClick = {})
        }
    }
}

@Composable
private fun ScoreLine(score: Int, extra: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Dimens.space16))
        Text(
            listOfNotNull(compactCount(score), extra).joinToString(" · "),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
