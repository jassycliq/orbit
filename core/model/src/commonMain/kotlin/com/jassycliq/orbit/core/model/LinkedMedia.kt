package com.jassycliq.orbit.core.model

/**
 * The media [url] leads to, for showing it where it's linked: an image, a GIF or video file, or a page on a host the
 * viewer can look up. Null for any other link. Nothing is known yet about its size.
 */
fun linkedMediaAt(url: String): Media? = when (val target = LinkRouter.route(url)) {
    is LinkTarget.Image -> image(target.url)
    is LinkTarget.Video -> Media.Video(target.url, hlsUrl = null, width = 0, height = 0, posterUrl = null, isGif = target.isGif)
    is LinkTarget.Hosted -> Media.Hosted(target.url, target.media.host, target.media.id, previewUrl = null, width = 0, height = 0)
    else -> null
}

private fun image(url: String) = Media.Image(url, width = 0, height = 0, animated = MediaLinks.isAnimatedImage(url))

/**
 * These blocks with the media their paragraphs link to as blocks of their own ([MdBlock.LinkedMedia]). A bare link or an
 * image makes way for what it links to; a link with words of its own stays in its sentence, and the media follows the
 * paragraph. Links under a spoiler and in tables stay links.
 */
fun List<MdBlock>.withLinkedMedia(): List<MdBlock> = LinkedMediaSplitter().split(this)

/** Every [MdBlock.LinkedMedia] in these blocks, in reading order. */
fun List<MdBlock>.linkedMedia(): List<MdBlock.LinkedMedia> = flatMap { block ->
    when (block) {
        is MdBlock.LinkedMedia -> listOf(block)
        is MdBlock.Quote -> block.blocks.linkedMedia()
        is MdBlock.ListBlock -> block.items.flatMap { it.linkedMedia() }
        else -> emptyList()
    }
}

private class LinkedMediaSplitter {
    private var count = 0

    fun split(blocks: List<MdBlock>): List<MdBlock> = blocks.flatMap { block ->
        when (block) {
            is MdBlock.Paragraph -> split(block, block.inlines, MdBlock::Paragraph)
            is MdBlock.Heading -> split(block, block.inlines, { block.copy(inlines = it) })
            is MdBlock.Quote -> listOf(MdBlock.Quote(split(block.blocks)))
            is MdBlock.ListBlock -> listOf(block.copy(items = block.items.map(::split)))
            is MdBlock.CodeBlock, is MdBlock.Table, is MdBlock.LinkedMedia, MdBlock.Rule -> listOf(block)
        }
    }

    private fun split(whole: MdBlock, inlines: List<MdInline>, textOf: (List<MdInline>) -> MdBlock): List<MdBlock> {
        val out = ArrayList<MdBlock>()
        val text = ArrayList<MdInline>()
        val after = ArrayList<MdBlock.LinkedMedia>()
        fun flush() {
            text.trimmed().takeIf { it.isNotEmpty() }?.let { out += textOf(it) }
            text.clear()
            out += after
            after.clear()
        }
        inlines.forEach { node ->
            val standsAlone = standalone(node)
            if (standsAlone != null) {
                flush()
                out += standsAlone
            } else {
                text += node
                mentioned(node, after)
            }
        }
        if (out.isEmpty() && after.isEmpty()) return listOf(whole)
        flush()
        return out
    }

    /** [node] as media, if it's nothing but that: an image, or a link that shows only its address. */
    private fun standalone(node: MdInline): MdBlock.LinkedMedia? = when (node) {
        is MdInline.Image -> block(node.url, linkedMediaAt(node.url) ?: image(node.url), node.children.plainText())
        is MdInline.Link -> {
            val label = node.children.plainText()
            val picture = node.children.singleOrNull() as? MdInline.Image
            when {
                picture != null -> linkedMediaAt(node.url)?.let { block(node.url, it, label) } ?: standalone(picture)
                label == node.url || "https://$label" == node.url -> linkedMediaAt(node.url)?.let { block(node.url, it, label) }
                else -> null
            }
        }
        else -> null
    }

    /** Adds the media that [node], which stays in the text, links to. */
    private fun mentioned(node: MdInline, into: MutableList<MdBlock.LinkedMedia>) {
        when (node) {
            is MdInline.Link -> linkedMediaAt(node.url)?.let { into += block(node.url, it, node.children.plainText()) }
            is MdInline.Image -> into += block(node.url, linkedMediaAt(node.url) ?: image(node.url), node.children.plainText())
            is MdInline.Styled -> node.children.forEach { mentioned(it, into) }
            is MdInline.Text, is MdInline.Code, is MdInline.Spoiler, MdInline.LineBreak -> Unit
        }
    }

    private fun block(url: String, media: Media, label: String) = MdBlock.LinkedMedia(url, media, label, count++)

    /** Without the space and line breaks that surrounded what was taken out; empty if that's all there is. */
    private fun List<MdInline>.trimmed(): List<MdInline> {
        val nodes = dropWhile(::isBlank).dropLastWhile(::isBlank).toMutableList()
        (nodes.firstOrNull() as? MdInline.Text)?.let { nodes[0] = MdInline.Text(it.text.trimStart()) }
        (nodes.lastOrNull() as? MdInline.Text)?.let { nodes[nodes.lastIndex] = MdInline.Text(it.text.trimEnd()) }
        return nodes
    }

    private fun isBlank(node: MdInline) = node == MdInline.LineBreak || (node is MdInline.Text && node.text.isBlank())
}
