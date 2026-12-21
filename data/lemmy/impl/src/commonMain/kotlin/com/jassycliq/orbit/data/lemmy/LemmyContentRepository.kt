package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostKind
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.SourceRequirement
import com.jassycliq.orbit.core.model.SourceSetup
import com.jassycliq.orbit.core.model.SourceStatus
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.NotSignedInException
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SourceSessionScope
import com.jassycliq.orbit.data.source.UnsupportedBySourceException
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.http.HttpMethod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

@Inject
@SingleIn(SourceSessionScope::class)
internal class LemmyContentRepository(
    private val api: LemmyApiClient,
    private val session: LemmySession,
    @SessionCoroutineScope sessionScope: CoroutineScope,
) : ContentRepository {

    /** The session's instance (`https://lemmy.world`), or null before one is picked. */
    private val baseUrl: String? = session.baseUrl

    private val dialect = api.dialect

    override val status: StateFlow<SourceStatus> = MutableStateFlow(SourceStatus(dialect.kind, lemmySetup(baseUrl)))

    // Instances can turn downvotes off; the site settings say so. Until they load (or if they can't), assume on.
    override val capabilities: StateFlow<SourceCapabilities> =
        flow { emit(lemmyCapabilities(dialect.capabilities, baseUrl?.let { runSuspendCatching { api.getOrNull("/site") }.getOrNull() })) }
            .stateIn(sessionScope, SharingStarted.Eagerly, dialect.capabilities)

    override fun route(url: String): LinkTarget = LemmyLinks.route(url, baseUrl)

    override fun userWebUrl(username: String): String = LemmyLinks.userUrl(baseUrl.orEmpty(), username)

    override fun communityWebUrl(name: String): String = LemmyLinks.communityUrl(baseUrl.orEmpty(), name)

    override suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post> {
        val listing = when (community?.lowercase()) {
            null, "" -> if (api.isSignedIn()) "Subscribed" else "All"
            "all", "popular" -> "All"
            "local" -> "Local"
            else -> null
        }
        val query = buildMap<String, Any?> {
            put("sort", sortType(sort, time))
            put("limit", LemmyPaging.LIMIT)
            if (listing != null) put("type_", listing) else put("community_name", community)
            putPage(after)
        }
        return postPage(api.get("/post/list", query), after)
    }

    override suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String?, context: Int): PostWithComments = coroutineScope {
        val post = async { post(postId) }
        if (commentId == null) {
            val views = api.get(
                "/comment/list",
                mapOf("post_id" to postId, "sort" to sort.lemmyValue, "max_depth" to MAX_DEPTH, "limit" to COMMENT_LIMIT, "type_" to "All"),
            ).arr("comments")
            val mapper = api.mapper()
            val loaded = post.await()
            var tree = mapper.commentTree(views)
            val topLevel = tree.size
            if (topLevel >= COMMENT_LIMIT) {
                tree = tree + CommentNode.More("${LemmyJson.PAGE_PREFIX}2", 0, parentId = "", count = (loaded.commentCount - views.size).coerceAtLeast(1), childIds = emptyList())
            }
            return@coroutineScope PostWithComments(loaded, tree)
        }
        // One comment's thread: start [context] levels above it (its path lists every ancestor).
        val target = api.get("/comment", mapOf("id" to commentId)).obj("comment_view")?.obj("comment")
        val ancestors = target?.str("path").orEmpty().split('.').drop(1)
        val index = ancestors.indexOf(commentId).takeIf { it >= 0 } ?: (ancestors.size - 1).coerceAtLeast(0)
        val rootIndex = (index - context.coerceIn(0, MAX_CONTEXT)).coerceAtLeast(0)
        val rootId = ancestors.getOrNull(rootIndex) ?: commentId
        val views = api.get(
            "/comment/list",
            mapOf("parent_id" to rootId, "sort" to sort.lemmyValue, "max_depth" to MAX_DEPTH, "limit" to COMMENT_LIMIT, "type_" to "All"),
        ).arr("comments")
        val tree = api.mapper().commentTree(views).filter { it.id == rootId }.ifEmpty { api.mapper().commentTree(views) }
        PostWithComments(post.await(), tree, hasMoreParents = rootIndex > 0)
    }

    /**
     * Finds another server's post, comment, community or user on this instance (federation gives them local
     * ids). Signed out, Lemmy only finds what this instance already has; nothing found hands back [url]
     * itself, which routes to the browser.
     */
    override suspend fun resolveShareLink(url: String): String {
        val resolved = api.getOrNull("/resolve_object", mapOf("q" to url)) ?: return url
        return LemmyLinks.resolvedUrl(api.baseUrl(), resolved, api.mapper()) ?: url
    }

    override suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode> {
        val mapper = api.mapper()
        if (more.id.startsWith(LemmyJson.PAGE_PREFIX)) {
            val page = more.id.removePrefix(LemmyJson.PAGE_PREFIX).toIntOrNull() ?: 2
            val views = api.get(
                "/comment/list",
                mapOf("post_id" to postId, "sort" to sort.lemmyValue, "max_depth" to MAX_DEPTH, "limit" to COMMENT_LIMIT, "page" to page, "type_" to "All"),
            ).arr("comments")
            val tree = mapper.commentTree(views)
            val next = if (tree.size >= COMMENT_LIMIT) {
                listOf(CommentNode.More("${LemmyJson.PAGE_PREFIX}${page + 1}", 0, "", (more.count - views.size).coerceAtLeast(1), emptyList()))
            } else {
                emptyList()
            }
            return tree + next
        }
        val views = api.get(
            "/comment/list",
            mapOf("parent_id" to more.parentId, "sort" to sort.lemmyValue, "max_depth" to MAX_DEPTH, "limit" to COMMENT_LIMIT, "type_" to "All"),
        ).arr("comments")
        val tree = mapper.commentTree(views)
        // The list includes the parent itself when the server returns it; its replies are what was missing.
        val replies = (tree.singleOrNull { it.id == more.parentId } as? CommentNode.Comment)?.replies ?: tree
        val shift = more.depth - (replies.firstOrNull()?.depth ?: more.depth)
        return replies.map { it.shiftDepth(shift) }
    }

    override suspend fun vote(target: ContentRef, direction: VoteDirection) {
        val score = when (direction) {
            VoteDirection.Up -> 1
            VoteDirection.Down -> -1
            VoteDirection.None -> 0
        }
        when (target) {
            is ContentRef.Post -> api.write("/post/like", buildJsonObject { put("post_id", target.lemmyId); put("score", score) })
            is ContentRef.Comment -> api.write("/comment/like", buildJsonObject { put("comment_id", target.lemmyId); put("score", score) })
            is ContentRef.Message -> throw UnsupportedBySourceException("Voting on messages")
        }
    }

    override suspend fun setSaved(target: ContentRef, saved: Boolean) {
        when (target) {
            is ContentRef.Post -> api.write("/post/save", buildJsonObject { put("post_id", target.lemmyId); put("save", saved) }, HttpMethod.Put)
            is ContentRef.Comment -> api.write("/comment/save", buildJsonObject { put("comment_id", target.lemmyId); put("save", saved) }, HttpMethod.Put)
            is ContentRef.Message -> throw UnsupportedBySourceException("Saving messages")
        }
    }

    override suspend fun report(target: ContentRef, reason: String) {
        when (target) {
            is ContentRef.Post -> api.write("/post/report", buildJsonObject { put("post_id", target.lemmyId); put("reason", reason) })
            is ContentRef.Comment -> api.write("/comment/report", buildJsonObject { put("comment_id", target.lemmyId); put("reason", reason) })
            is ContentRef.Message -> api.write("/private_message/report", buildJsonObject { put("private_message_id", target.lemmyId); put("reason", reason) })
        }
    }

    override suspend fun setHidden(target: ContentRef.Post, hidden: Boolean) = hide(listOf(target), hidden)

    override suspend fun hideAll(targets: List<ContentRef.Post>) = targets.chunked(HIDE_BATCH).forEach { hide(it, hidden = true) }

    private suspend fun hide(targets: List<ContentRef.Post>, hidden: Boolean) {
        if (!dialect.hidesInBatches) {
            targets.forEach { api.write("/post/hide", buildJsonObject { put("post_id", it.lemmyId); put("hidden", hidden) }) }
            return
        }
        api.write("/post/hide", buildJsonObject {
            putJsonArray("post_ids") { targets.forEach { add(it.lemmyId) } }
            put("hide", hidden)
        })
    }

    override suspend fun user(username: String): UserProfile {
        val root = api.get("/user", mapOf("username" to username, "limit" to 1))
        return api.mapper().profile(root.obj("person_view") ?: error("User not found"))
    }

    override suspend fun userListing(
        username: String,
        section: ProfileSection,
        sort: ProfileSort,
        time: TimeRange?,
        after: String?,
    ): Page<ProfileItem> {
        val page = LemmyPaging.pageOf(after)
        val mapper = api.mapper()
        if (section == ProfileSection.Upvoted) {
            if (!api.isSignedIn()) throw NotSignedInException()
            val posts = api.get("/post/list", mapOf("liked_only" to true, "type_" to "All", "sort" to "New", "page" to page, "limit" to LemmyPaging.LIMIT)).arr("posts")
            return Page(posts.map { ProfileItem.PostItem(mapper.post(it)) }, LemmyPaging.nextPage(page, posts.size))
        }
        if (section.selfOnly && !api.isSignedIn()) throw NotSignedInException()
        val root = api.get(
            "/user",
            mapOf(
                "username" to username,
                "sort" to sortType(sort, time).takeIf { section.sortable },
                "saved_only" to (section == ProfileSection.Saved).takeIf { it },
                "page" to page,
                "limit" to LemmyPaging.LIMIT,
                // PieFed sends a person's posts and comments only when asked.
                "include_content" to true.takeIf { dialect == LemmyDialect.PieFed },
            ),
        )
        val posts = if (section == ProfileSection.Comments) emptyList() else root.arr("posts")
        val comments = if (section == ProfileSection.Posts) emptyList() else root.arr("comments")
        val items = posts.map { ProfileItem.PostItem(mapper.post(it), isHidden = mapper.isHidden(it)) to LemmyJson.epochSeconds(it.obj("post")?.str("published")) } +
            comments.map { ProfileItem.CommentItem(mapper.userComment(it)) to LemmyJson.epochSeconds(it.obj("comment")?.str("published")) }
        // Overview and Saved mix both kinds; Lemmy sorts each list on its own, so interleave newest first.
        val ordered = if (posts.isNotEmpty() && comments.isNotEmpty()) items.sortedByDescending { it.second } else items
        return Page(ordered.map { it.first }, LemmyPaging.nextPage(page, maxOf(posts.size, comments.size)))
    }

    override suspend fun postsByIds(ids: List<String>): List<Post> = coroutineScope {
        ids.chunked(PARALLEL_LOOKUPS).flatMap { batch ->
            batch.map { id -> async { postOrNull(id) } }.awaitAll()
        }.filterNotNull()
    }

    // Deleted or no longer on this instance: skipped, as the interface allows.
    private suspend fun postOrNull(id: String): Post? =
        api.getOrNull("/post", mapOf("id" to id))?.obj("post_view")?.let { api.mapper().post(it) }

    private suspend fun post(id: String): Post {
        val view = api.get("/post", mapOf("id" to id)).obj("post_view") ?: throw api.failure(404, "couldnt_find_post")
        return api.mapper().post(view)
    }

    override suspend fun setFollowing(username: String, following: Boolean) = throw UnsupportedBySourceException("Following users")

    override suspend fun setFriend(username: String, friend: Boolean) = throw UnsupportedBySourceException("Friends")

    override suspend fun setBlocked(username: String, blocked: Boolean) {
        api.write("/user/block", buildJsonObject { put("person_id", personId(username)); put("block", blocked) })
    }

    override suspend fun blockedUsers(): List<BlockedUser> {
        if (!api.isSignedIn()) throw NotSignedInException()
        return api.mapper().blockedUsers(api.get("/site"))
    }

    override suspend fun friends(): List<Friend> = throw UnsupportedBySourceException("Friends")

    override suspend fun searchCommunities(query: String): List<Subreddit> {
        if (query.isBlank()) return emptyList()
        val root = api.get("/search", mapOf("q" to query, "type_" to "Communities", "listing_type" to "All", "sort" to "TopAll", "limit" to LemmyPaging.LIMIT))
        val mapper = api.mapper()
        return root.arr("communities").map(mapper::community)
    }

    // Search pages by number on both Lemmy and PieFed. Home, Popular, All and Local search the whole instance's view.
    override suspend fun searchPosts(query: String, community: String?, sort: SearchSort, time: TimeRange?, after: String?): Page<Post> {
        val page = LemmyPaging.pageOf(after)
        val scoped = community?.takeUnless { it.isBlank() || it.lowercase() in SITE_WIDE }
        val root = api.get(
            "/search",
            buildMap<String, Any?> {
                put("q", query)
                put("type_", "Posts")
                put("sort", sortType(sort, time.takeIf { sort.supportsTimeRange }))
                put("listing_type", if (community?.lowercase() == "local") "Local" else "All")
                put("limit", LemmyPaging.LIMIT)
                put("page", page)
                scoped?.let { put("community_name", it) }
            },
        )
        val posts = root.arr("posts")
        val mapper = api.mapper()
        return Page(posts.map(mapper::post), LemmyPaging.nextPage(page, posts.size))
    }

    override suspend fun searchUsers(query: String): List<UserProfile> {
        if (query.isBlank()) return emptyList()
        val root = api.get("/search", mapOf("q" to query, "type_" to "Users", "listing_type" to "All", "sort" to "TopAll", "limit" to LemmyPaging.LIMIT))
        val mapper = api.mapper()
        return root.arr("users").map(mapper::profile)
    }

    override suspend fun trendingCommunities(): List<Subreddit> {
        val root = api.get("/community/list", mapOf("type_" to "All", "sort" to "Hot", "limit" to TRENDING_LIMIT))
        val mapper = api.mapper()
        return root.arr("communities").map(mapper::community)
    }

    // Lemmy and PieFed keep "Blur NSFW" on the signed-in user's local settings, returned with the site. Every
    // feed asks, so the answer is kept for the account's token.
    private var nsfwBlur: Pair<String, Boolean?>? = null

    override suspend fun accountBlursNsfw(): Boolean? {
        val token = session.token() ?: return null
        nsfwBlur?.let { (key, value) -> if (key == token) return value }
        val value = api.get("/site").obj("my_user")?.obj("local_user_view")?.obj("local_user")?.bool("blur_nsfw")
        nsfwBlur = token to value
        return value
    }

    override suspend fun subscriptions(): List<Subreddit> {
        if (!api.isSignedIn()) return emptyList()
        val mapper = api.mapper()
        val all = ArrayList<Subreddit>()
        var page = 1
        while (all.size < MAX_SUBSCRIPTIONS) {
            val batch = api.get("/community/list", mapOf("type_" to "Subscribed", "limit" to SUBSCRIPTION_PAGE, "page" to page)).arr("communities")
            all += batch.map(mapper::community)
            if (batch.size < SUBSCRIPTION_PAGE) break
            page++
        }
        return all.sortedBy { it.name.lowercase() }
    }

    override suspend fun community(name: String): CommunityInfo = api.mapper().communityInfo(communityResponse(name))

    override suspend fun communityModerators(name: String): List<String> = api.mapper().moderators(communityResponse(name))

    override suspend fun setSubscribed(name: String, subscribed: Boolean) {
        val id = communityResponse(name).obj("community_view")?.obj("community")?.long("id")
            ?: throw api.failure(404, "couldnt_find_community")
        api.write("/community/follow", buildJsonObject { put("community_id", id); put("follow", subscribed) })
    }

    /** `GET /community` by name (`name` or `name@host`); signed in, it says whether you follow it. */
    private suspend fun communityResponse(name: String): JsonObject =
        api.get("/community", mapOf("name" to name.removePrefix("c/").removePrefix("!")))

    override suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment {
        val body = buildJsonObject {
            put(dialect.commentTextField, markdown)
            when (parent) {
                is ContentRef.Post -> put("post_id", parent.lemmyId)
                is ContentRef.Comment -> {
                    put("post_id", postIdOf(parent))
                    put("parent_id", parent.lemmyId)
                }
                is ContentRef.Message -> throw UnsupportedBySourceException("Commenting on messages")
            }
        }
        val view = api.write("/comment", body).obj("comment_view") ?: error("${dialect.serviceName} didn't return the comment.")
        return api.mapper().comment(view, depth = 0)
    }

    override suspend fun editText(target: ContentRef, markdown: String): String = when (target) {
        is ContentRef.Post -> api.write("/post", buildJsonObject { put("post_id", target.lemmyId); put("body", markdown) }, HttpMethod.Put)
            .obj("post_view")?.obj("post")?.str("body") ?: markdown
        is ContentRef.Comment -> api.write("/comment", buildJsonObject { put("comment_id", target.lemmyId); put(dialect.commentTextField, markdown) }, HttpMethod.Put)
            .obj("comment_view")?.obj("comment")?.let(LemmyJson::commentText) ?: markdown
        is ContentRef.Message -> throw UnsupportedBySourceException("Editing messages")
    }

    override suspend fun delete(target: ContentRef) {
        when (target) {
            is ContentRef.Post -> api.write("/post/delete", buildJsonObject { put("post_id", target.lemmyId); put("deleted", true) })
            is ContentRef.Comment -> api.write("/comment/delete", buildJsonObject { put("comment_id", target.lemmyId); put("deleted", true) })
            is ContentRef.Message -> api.write("/private_message/delete", buildJsonObject { put("private_message_id", target.lemmyId); put("deleted", true) })
        }
    }

    override suspend fun setNsfw(target: ContentRef.Post, nsfw: Boolean) {
        api.write("/post", buildJsonObject { put("post_id", target.lemmyId); put("nsfw", nsfw) }, HttpMethod.Put)
    }

    // `my_user.moderates` on the site answer: one entry per community, with the community beside you.
    override suspend fun moderatedCommunities(): List<Subreddit> {
        if (!api.isSignedIn()) return emptyList()
        return api.mapper().moderatedCommunities(api.get("/site"))
    }

    override suspend fun submitPost(submission: PostSubmission): String {
        submission.problem?.let { throw IllegalArgumentException("Not ready to submit: $it") }
        val name = PostSubmission.normalizeSubreddit(submission.subreddit).removePrefix("c/").removePrefix("!")
        val communityId = api.get("/community", mapOf("name" to name)).obj("community_view")?.obj("community")?.long("id")
            ?: throw api.failure(404, "couldnt_find_community")
        val body = buildJsonObject {
            put(dialect.postTitleField, submission.title.trim())
            put("community_id", communityId)
            put("nsfw", submission.isNsfw)
            when (submission.kind) {
                PostKind.Text -> put("body", submission.body)
                PostKind.Link -> put("url", submission.url.trim())
                PostKind.Image -> put("url", submission.imageUrl)
                PostKind.Crosspost -> throw UnsupportedBySourceException("Crossposts")
            }
        }
        return (api.write("/post", body).obj("post_view")?.obj("post")?.long("id") ?: error("${dialect.serviceName} didn't return the post.")).toString()
    }

    /** A person's numeric id, which Lemmy's block and message endpoints take instead of a name. */
    private suspend fun personId(username: String): Long =
        api.get("/user", mapOf("username" to username, "limit" to 1)).obj("person_view")?.obj("person")?.long("id")
            ?: throw api.failure(404, "couldnt_find_person")

    private suspend fun postIdOf(comment: ContentRef.Comment): Long =
        api.get("/comment", mapOf("id" to comment.lemmyId)).obj("comment_view")?.obj("comment")?.long("post_id")
            ?: throw api.failure(404, "couldnt_find_comment")

    private suspend fun postPage(root: JsonObject, after: String?): Page<Post> {
        val mapper = api.mapper()
        val posts = root.arr("posts")
        // Lemmy 0.19 returns an opaque cursor, PieFed the next page's number; older Lemmy only pages by number.
        val next = root.str("next_page")?.let { if (dialect.pagesByCursor) CURSOR + it else it }
            ?: if (posts.size >= LemmyPaging.LIMIT) (LemmyPaging.pageOf(after?.takeUnless { it.startsWith(CURSOR) }) + 1).toString() else null
        return Page(posts.map(mapper::post), next.takeIf { posts.isNotEmpty() })
    }

    private fun MutableMap<String, Any?>.putPage(after: String?) {
        when {
            after == null -> Unit
            after.startsWith(CURSOR) -> put("page_cursor", after.removePrefix(CURSOR))
            else -> put("page", LemmyPaging.pageOf(after))
        }
    }

    private fun CommentNode.shiftDepth(delta: Int): CommentNode = when (this) {
        is CommentNode.More -> copy(depth = depth + delta)
        is CommentNode.Comment -> copy(depth = depth + delta, replies = replies.map { it.shiftDepth(delta) })
    }

    private companion object {
        const val CURSOR = "c:"
        const val MAX_DEPTH = 8
        const val COMMENT_LIMIT = 50
        const val MAX_CONTEXT = 8
        const val HIDE_BATCH = 50
        const val PARALLEL_LOOKUPS = 10
        const val SUBSCRIPTION_PAGE = 50
        const val MAX_SUBSCRIPTIONS = 1_000
        const val TRENDING_LIMIT = 10
        val SITE_WIDE = setOf("all", "popular", "local")
    }
}

/** Nothing on Lemmy works until an instance is picked; signing in is optional for browsing. */
internal fun lemmySetup(baseUrl: String?): SourceSetup =
    if (baseUrl == null) SourceSetup.NotConfigured(listOf(SourceRequirement.InstanceUrl)) else SourceSetup.Ready
