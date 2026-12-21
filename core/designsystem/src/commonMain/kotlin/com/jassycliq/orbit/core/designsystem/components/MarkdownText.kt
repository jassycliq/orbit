package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.Markdown
import com.jassycliq.orbit.core.model.MdAlign
import com.jassycliq.orbit.core.model.MdBlock
import com.jassycliq.orbit.core.model.MdInline
import com.jassycliq.orbit.core.model.MdStyle

/**
 * Renders Reddit markdown (comments, self posts, composer preview). Links go to [onLinkClick] so the
 * caller can route Reddit links in-app and media to the viewer; spoilers stay covered until tapped.
 * Taps outside links fall through to the parent (comment rows keep tap-to-collapse).
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    maxBlocks: Int = Int.MAX_VALUE,
    onLinkClick: (String) -> Unit,
) {
    val blocks = remember(markdown) { Markdown.parse(markdown) }
    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(Dimens.space8),
        content = { blocks.take(maxBlocks).forEach { MarkdownBlock(it, style, onLinkClick) } },
    )
}

@Composable
private fun MarkdownBlock(block: MdBlock, style: TextStyle, onLinkClick: (String) -> Unit) {
    val typography = MaterialTheme.typography
    when (block) {
        is MdBlock.Paragraph -> InlineText(block.inlines, style, onLinkClick)
        is MdBlock.Heading -> InlineText(
            block.inlines,
            when (block.level) {
                1 -> typography.titleLarge
                2 -> typography.titleMedium
                else -> typography.titleSmall
            }.copy(fontWeight = FontWeight.Bold),
            onLinkClick,
        )
        is MdBlock.Quote -> Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraSmall),
            )
            Column(Modifier.padding(start = Dimens.space8), verticalArrangement = Arrangement.spacedBy(Dimens.space8)) {
                val quoteStyle = style.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                block.blocks.forEach { MarkdownBlock(it, quoteStyle, onLinkClick) }
            }
        }
        is MdBlock.ListBlock -> Column(verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
            block.items.forEachIndexed { index, item ->
                Row {
                    Text(
                        if (block.ordered) "${block.start + index}." else "•",
                        style = style,
                        textAlign = TextAlign.End,
                        modifier = Modifier.widthIn(min = 20.dp).padding(end = Dimens.space8),
                    )
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Dimens.space4),
                        content = { item.forEach { MarkdownBlock(it, style, onLinkClick) } },
                    )
                }
            }
        }
        is MdBlock.CodeBlock -> Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                block.code,
                style = style.copy(fontFamily = FontFamily.Monospace),
                softWrap = false,
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(Dimens.space8),
            )
        }
        MdBlock.Rule -> HorizontalDivider(Modifier.padding(vertical = Dimens.space4))
        is MdBlock.Table -> MarkdownTable(block, style, onLinkClick)
    }
}

@Composable
private fun MarkdownTable(table: MdBlock.Table, style: TextStyle, onLinkClick: (String) -> Unit) {
    val columns = maxOf(table.header.size, table.rows.maxOfOrNull { it.size } ?: 0)
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            TableRow(table, table.header, columns, header = true, style, onLinkClick)
            table.rows.forEach { row ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow(table, row, columns, header = false, style, onLinkClick)
            }
        }
    }
}

@Composable
private fun TableRow(
    table: MdBlock.Table,
    cells: List<List<MdInline>>,
    columns: Int,
    header: Boolean,
    style: TextStyle,
    onLinkClick: (String) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Dimens.space8, vertical = Dimens.space4)) {
        repeat(columns) { col ->
            val align = when (table.alignments.getOrNull(col)) {
                MdAlign.Center -> TextAlign.Center
                MdAlign.End -> TextAlign.End
                else -> TextAlign.Start
            }
            Box(Modifier.weight(1f).padding(horizontal = Dimens.space4)) {
                InlineText(
                    cells.getOrNull(col).orEmpty(),
                    style.copy(textAlign = align, fontWeight = if (header) FontWeight.Bold else style.fontWeight),
                    onLinkClick,
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun InlineText(inlines: List<MdInline>, style: TextStyle, onLinkClick: (String) -> Unit, modifier: Modifier = Modifier) {
    val revealed = remember(inlines) { mutableStateMapOf<Int, Boolean>() }
    val colors = InlineColors(
        link = MaterialTheme.colorScheme.primary,
        codeBackground = MaterialTheme.colorScheme.surfaceContainerHighest,
        spoilerCover = MaterialTheme.colorScheme.onSurfaceVariant,
        spoilerRevealed = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
    val text = buildInline(inlines, colors, revealed, onLinkClick)
    Text(text, style = style, color = style.color.takeOrElse(LocalContentColor.current), modifier = modifier)
}

private fun Color.takeOrElse(fallback: Color): Color = if (this == Color.Unspecified) fallback else this

private class InlineColors(val link: Color, val codeBackground: Color, val spoilerCover: Color, val spoilerRevealed: Color)

private fun buildInline(
    inlines: List<MdInline>,
    colors: InlineColors,
    revealed: SnapshotStateMap<Int, Boolean>,
    onLinkClick: (String) -> Unit,
): AnnotatedString = buildAnnotatedString {
    var spoilerIndex = 0

    fun AnnotatedString.Builder.appendNodes(nodes: List<MdInline>, linksEnabled: Boolean) {
        nodes.forEach { node ->
            when (node) {
                is MdInline.Text -> append(node.text)
                MdInline.LineBreak -> append('\n')
                is MdInline.Code -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = colors.codeBackground)) {
                    append(node.code)
                }
                is MdInline.Styled -> withStyle(
                    when (node.style) {
                        MdStyle.Bold -> SpanStyle(fontWeight = FontWeight.Bold)
                        MdStyle.Italic -> SpanStyle(fontStyle = FontStyle.Italic)
                        MdStyle.Strikethrough -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                        MdStyle.Superscript -> SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.8.em)
                    },
                ) { appendNodes(node.children, linksEnabled) }
                is MdInline.Link -> if (linksEnabled) {
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = node.url,
                            styles = TextLinkStyles(SpanStyle(color = colors.link)),
                            linkInteractionListener = LinkInteractionListener { onLinkClick(node.url) },
                        ),
                    ) { appendNodes(node.children, linksEnabled = false) }
                } else {
                    appendNodes(node.children, linksEnabled = false)
                }
                is MdInline.Spoiler -> {
                    val index = spoilerIndex++
                    val isRevealed = revealed[index] == true
                    if (isRevealed) {
                        withStyle(SpanStyle(background = colors.spoilerRevealed)) { appendNodes(node.children, linksEnabled) }
                    } else {
                        // Covered: same-colored text on the cover, tap to reveal (links inside stay inert).
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "spoiler:$index",
                                styles = TextLinkStyles(SpanStyle(color = colors.spoilerCover, background = colors.spoilerCover)),
                                linkInteractionListener = LinkInteractionListener { revealed[index] = true },
                            ),
                        ) { appendNodes(node.children, linksEnabled = false) }
                    }
                }
            }
        }
    }
    appendNodes(inlines, linksEnabled = true)
}
