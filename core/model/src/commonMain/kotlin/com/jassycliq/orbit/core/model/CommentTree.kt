package com.jassycliq.orbit.core.model

/** A row in the flattened, renderable comment list. */
data class CommentRow(
    val node: CommentNode,
    /** Number of descendants hidden under this row when it's collapsed (0 when expanded). */
    val hiddenCount: Int,
    val isCollapsed: Boolean,
    /** Id of the top-level comment this row belongs to (for "Collapse to Top" + jump to next). */
    val topLevelId: String,
)

object CommentTree {
    /**
     * Flattens [roots] depth-first, skipping the children of any comment whose id is in [collapsed].
     * A collapsed comment stays visible (as a single summary row), matching Apollo's tap-to-collapse.
     */
    fun flatten(roots: List<CommentNode>, collapsed: Set<String>): List<CommentRow> {
        val out = ArrayList<CommentRow>()
        fun visit(node: CommentNode, topLevelId: String) {
            val isCollapsed = node.id in collapsed
            out += CommentRow(
                node = node,
                hiddenCount = if (isCollapsed) descendantCount(node) else 0,
                isCollapsed = isCollapsed,
                topLevelId = topLevelId,
            )
            if (!isCollapsed && node is CommentNode.Comment) {
                node.replies.forEach { visit(it, topLevelId) }
            }
        }
        roots.forEach { visit(it, it.id) }
        return out
    }

    fun descendantCount(node: CommentNode): Int = when (node) {
        is CommentNode.More -> 0
        is CommentNode.Comment -> node.replies.sumOf { 1 + descendantCount(it) }
    }

    /** Index of the next top-level comment after [fromIndex] (the floating "jump" button). */
    fun nextTopLevelIndex(rows: List<CommentRow>, fromIndex: Int): Int? =
        rows.withIndex().firstOrNull { (i, row) -> i > fromIndex && row.node.depth == 0 }?.index

    /** Replaces a "load more" stub with the comments it expanded to. */
    fun replaceMore(roots: List<CommentNode>, moreId: String, loaded: List<CommentNode>): List<CommentNode> =
        roots.flatMap { node ->
            when {
                node is CommentNode.More && node.id == moreId -> loaded
                node is CommentNode.Comment -> listOf(node.copy(replies = replaceMore(node.replies, moreId, loaded)))
                else -> listOf(node)
            }
        }

    /** Applies [transform] to the comment with [id], wherever it is in the tree. */
    fun update(
        roots: List<CommentNode>,
        id: String,
        transform: (CommentNode.Comment) -> CommentNode.Comment,
    ): List<CommentNode> = roots.map { node ->
        when {
            node is CommentNode.Comment && node.id == id -> transform(node)
            node is CommentNode.Comment -> node.copy(replies = update(node.replies, id, transform))
            else -> node
        }
    }
}
