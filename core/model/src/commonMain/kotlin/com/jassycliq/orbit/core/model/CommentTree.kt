package com.jassycliq.orbit.core.model

/** A row in the flattened, renderable comment list. */
data class CommentRow(
    val node: CommentNode,
    /** Number of descendants hidden under this row when it's collapsed (0 when expanded). */
    val hiddenCount: Int,
    val isCollapsed: Boolean,
    /** Id of the top-level comment this row belongs to (for "Collapse to Top" + jump to next). */
    val topLevelId: String,
    /** Posted since your previous visit to this post (Apollo's New Comments Highlightifier). */
    val isNew: Boolean = false,
    /** The comment a permalink or inbox reply pointed at, in the isolated context view. */
    val isFocused: Boolean = false,
)

/**
 * What [CommentTree.flatten] should mark: comments newer than [newSinceSeconds] (except [me]'s own), and
 * the [focusedId] comment.
 */
data class CommentMarks(
    val newSinceSeconds: Long? = null,
    val me: String? = null,
    val focusedId: String? = null,
    /** Also new: comments the Live sort inserted while you were reading. */
    val alsoNew: Set<String> = emptySet(),
) {
    fun isNew(node: CommentNode): Boolean {
        if (node !is CommentNode.Comment || node.author.equals(me, ignoreCase = true)) return false
        return node.id in alsoNew || newSinceSeconds != null && node.createdUtcSeconds > newSinceSeconds
    }
}

/** What [CommentTree.refresh] made of a fresh load: the updated [tree], and the ids posted since, in thread order. */
data class RefreshedComments(val tree: List<CommentNode>, val newIds: List<String>)

object CommentTree {
    /**
     * Flattens [roots] depth-first, skipping the children of any comment whose id is in [collapsed].
     * A collapsed comment stays visible (as a single summary row), matching Apollo's tap-to-collapse.
     */
    fun flatten(roots: List<CommentNode>, collapsed: Set<String>, marks: CommentMarks = CommentMarks()): List<CommentRow> {
        val out = ArrayList<CommentRow>()
        fun visit(node: CommentNode, topLevelId: String) {
            val isCollapsed = node.id in collapsed
            out += CommentRow(
                node = node,
                hiddenCount = if (isCollapsed) descendantCount(node) else 0,
                isCollapsed = isCollapsed,
                topLevelId = topLevelId,
                isNew = marks.isNew(node),
                isFocused = node.id == marks.focusedId,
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

    /** Index of the closest top-level comment before [fromIndex] (press and hold the jump button). */
    fun previousTopLevelIndex(rows: List<CommentRow>, fromIndex: Int): Int? =
        rows.withIndex().lastOrNull { (i, row) -> i < fromIndex && row.node.depth == 0 }?.index

    /** Index of the next comment posted since your last visit, after [fromIndex]. */
    fun nextNewIndex(rows: List<CommentRow>, fromIndex: Int): Int? =
        rows.withIndex().firstOrNull { (i, row) -> i > fromIndex && row.isNew }?.index

    /** Index of the closest new comment before [fromIndex]. */
    fun previousNewIndex(rows: List<CommentRow>, fromIndex: Int): Int? =
        rows.withIndex().lastOrNull { (i, row) -> i < fromIndex && row.isNew }?.index

    /**
     * The comments a Share as Image of [id] shows, top to bottom: with [parents] its ancestor chain first,
     * then the comment, then its loaded replies down to [replyDepth] levels (Apollo's − / + count), in thread
     * order. Empty when [id] isn't loaded.
     */
    fun shareThread(tree: List<CommentNode>, id: String, parents: Boolean, replyDepth: Int): List<CommentNode.Comment> {
        val path = pathTo(tree, id) ?: return emptyList()
        val target = path.last()
        val above = if (parents) path.dropLast(1) else emptyList()
        return above + target + descendants(target.replies, replyDepth)
    }

    /** How many reply levels sit under [id] (what the Share as Image reply count can go up to). */
    fun replyLevels(tree: List<CommentNode>, id: String): Int {
        fun levels(nodes: List<CommentNode>): Int =
            nodes.filterIsInstance<CommentNode.Comment>().maxOfOrNull { 1 + levels(it.replies) } ?: 0
        return pathTo(tree, id)?.last()?.let { levels(it.replies) } ?: 0
    }

    private fun pathTo(nodes: List<CommentNode>, id: String): List<CommentNode.Comment>? {
        for (node in nodes) {
            if (node !is CommentNode.Comment) continue
            if (node.id == id) return listOf(node)
            pathTo(node.replies, id)?.let { return listOf(node) + it }
        }
        return null
    }

    private fun descendants(nodes: List<CommentNode>, depth: Int): List<CommentNode.Comment> =
        if (depth <= 0) emptyList() else nodes.filterIsInstance<CommentNode.Comment>().flatMap { listOf(it) + descendants(it.replies, depth - 1) }

    /** Row index of the comment directly above [index]'s comment in its thread (Parent Comment), or null at the top level. */
    fun parentIndex(rows: List<CommentRow>, index: Int): Int? {
        val depth = rows.getOrNull(index)?.node?.depth ?: return null
        if (depth == 0) return null
        return (index - 1 downTo 0).firstOrNull { rows[it].node.depth == depth - 1 }
    }

    /**
     * Where the floating jump button goes from [fromIndex] (the first visible row, -1 above the comments).
     * In [JumpMode.NewComments] it steps through new comments, and falls back to threads when there are none.
     */
    fun jumpTarget(rows: List<CommentRow>, fromIndex: Int, mode: JumpMode, forward: Boolean): Int? {
        val byNew = mode == JumpMode.NewComments && rows.any { it.isNew }
        return when {
            byNew && forward -> nextNewIndex(rows, fromIndex)
            byNew -> previousNewIndex(rows, fromIndex)
            forward -> nextTopLevelIndex(rows, fromIndex)
            else -> previousTopLevelIndex(rows, fromIndex)
        }
    }

    /** Top-level comments that have replies: what "Collapse Child Comments" collapses. */
    fun topLevelParentIds(roots: List<CommentNode>): Set<String> =
        roots.filter { it is CommentNode.Comment && it.replies.isNotEmpty() }.mapTo(LinkedHashSet()) { it.id }

    /**
     * Comments collapsed when a thread opens: AutoModerator's, stickied ones and those by people you blocked, per
     * the user's settings.
     */
    fun autoCollapsedIds(roots: List<CommentNode>, autoModerator: Boolean, stickied: Boolean, blocked: Boolean = false): Set<String> {
        val out = LinkedHashSet<String>()
        fun visit(node: CommentNode) {
            if (node !is CommentNode.Comment) return
            val auto = autoModerator && node.author.equals(AUTOMODERATOR, ignoreCase = true) ||
                stickied && node.isStickied ||
                blocked && node.authorBlocked
            if (auto) out += node.id
            node.replies.forEach(::visit)
        }
        roots.forEach(::visit)
        return out
    }

    /** Shifts depths so the shallowest root sits at 0 (context responses can start mid-thread). */
    fun normalizeDepth(roots: List<CommentNode>): List<CommentNode> {
        val base = roots.minOfOrNull { it.depth } ?: return roots
        if (base == 0) return roots
        fun CommentNode.shift(): CommentNode = when (this) {
            is CommentNode.More -> copy(depth = depth - base)
            is CommentNode.Comment -> copy(depth = depth - base, replies = replies.map { it.shift() })
        }
        return roots.map { it.shift() }
    }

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

    /**
     * Inserts a freshly posted [reply] first under [parentId] (or first at the top level when
     * [parentId] is null), fixing its depth to sit one level below the parent.
     */
    fun insertReply(roots: List<CommentNode>, parentId: String?, reply: CommentNode.Comment): List<CommentNode> {
        if (parentId == null) return listOf(reply.copy(depth = 0)) + roots
        return roots.map { node ->
            when {
                node is CommentNode.Comment && node.id == parentId ->
                    node.copy(replies = listOf(reply.copy(depth = node.depth + 1)) + node.replies)
                node is CommentNode.Comment -> node.copy(replies = insertReply(node.replies, parentId, reply))
                else -> node
            }
        }
    }

    /**
     * Removes a deleted comment. One with replies stays as a "[deleted]" placeholder, like Reddit
     * shows it, so its replies keep their place.
     */
    fun delete(roots: List<CommentNode>, id: String): List<CommentNode> = roots.mapNotNull { node ->
        when {
            node is CommentNode.Comment && node.id == id ->
                if (node.replies.isEmpty()) null else node.copy(author = DELETED, body = DELETED, isSubmitter = false, flair = null)
            node is CommentNode.Comment -> node.copy(replies = delete(node.replies, id))
            else -> node
        }
    }

    /**
     * Ids to expand so [id]'s text shows (Find in Comments landing on a match inside a collapsed thread): its
     * ancestors and itself. Empty when [id] isn't loaded.
     */
    fun revealIds(roots: List<CommentNode>, id: String): Set<String> = pathTo(roots, id)?.mapTo(LinkedHashSet()) { it.id }.orEmpty()

    /**
     * Live sort: puts the top-level comments in [newest] that aren't loaded yet above the rest, newest first,
     * and returns the new tree with the ids it added.
     */
    fun mergeNewest(roots: List<CommentNode>, newest: List<CommentNode>): Pair<List<CommentNode>, List<String>> {
        val known = roots.mapTo(HashSet()) { it.id }
        val added = newest.filter { it is CommentNode.Comment && it.id !in known }.map { it as CommentNode.Comment }
        if (added.isEmpty()) return roots to emptyList()
        val fresh = added.sortedByDescending { it.createdUtcSeconds }.map { it.copy(depth = 0) }
        return (fresh + roots) to fresh.map { it.id }
    }

    /**
     * Brings the comments on screen up to date with a [fresh] load without moving any of them: scores, votes and
     * edits change in place, and nothing is added, removed or reordered. Comments posted since [shown] was loaded are
     * only counted, in [RefreshedComments.newIds], for the reader to bring in. A comment [fresh] has only because the
     * source picked others for its first page isn't new.
     */
    fun refresh(shown: List<CommentNode>, fresh: List<CommentNode>): RefreshedComments {
        val known = HashSet<String>()
        var newest = Long.MIN_VALUE
        fun learn(node: CommentNode) {
            known += node.id
            when (node) {
                is CommentNode.More -> known += node.childIds
                is CommentNode.Comment -> {
                    newest = maxOf(newest, node.createdUtcSeconds)
                    node.replies.forEach(::learn)
                }
            }
        }
        shown.forEach(::learn)
        val byId = LinkedHashMap<String, CommentNode.Comment>()
        fun index(node: CommentNode) {
            if (node !is CommentNode.Comment) return
            byId[node.id] = node
            node.replies.forEach(::index)
        }
        fresh.forEach(::index)
        fun update(node: CommentNode): CommentNode = when (node) {
            is CommentNode.More -> node
            is CommentNode.Comment -> (byId[node.id] ?: node).copy(depth = node.depth, replies = node.replies.map(::update))
        }
        return RefreshedComments(
            tree = shown.map(::update),
            newIds = byId.values.filter { it.id !in known && it.createdUtcSeconds > newest }.map { it.id },
        )
    }

    /** Finds the comment with [id] anywhere in the tree. */
    fun find(roots: List<CommentNode>, id: String): CommentNode.Comment? {
        for (node in roots) {
            if (node !is CommentNode.Comment) continue
            if (node.id == id) return node
            find(node.replies, id)?.let { return it }
        }
        return null
    }

    const val DELETED = "[deleted]"
    const val AUTOMODERATOR = "AutoModerator"
}
