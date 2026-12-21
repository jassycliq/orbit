package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.CommunityRule
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.FlairTemplate
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Multireddit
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
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.NotSignedInException
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SourceKey
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.ktor.http.HttpMethod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@SingleIn(SourceSessionScope::class)
@ContributesIntoMap(SourceSessionScope::class, binding = binding<ContentRepository>())
@SourceKey(SourceKind.Reddit)
internal class RedditRepositoryImpl(
    private val api: RedditApiClient,
    settings: SettingsRepository,
    @SessionCoroutineScope sessionScope: CoroutineScope,
) : ContentRepository {

    override val status: StateFlow<SourceStatus> = settings.credentials
        .map { SourceStatus(SourceKind.Reddit, redditSetup(it)) }
        .stateIn(sessionScope, SharingStarted.Eagerly, SourceStatus(SourceKind.Reddit, SourceSetup.Ready))

    override val capabilities: StateFlow<SourceCapabilities> = MutableStateFlow(SourceCapabilities.All)

    override suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post> {
        val path = if (community.isNullOrBlank()) "/${sort.path}" else "/r/$community/${sort.path}"
        val root = api.get(
            path,
            mapOf(
                "after" to after,
                "limit" to "50",
                "t" to time?.takeIf { sort.supportsTimeRange }?.apiValue,
            ),
        )
        return RedditJson.postListing(root)
    }

    override suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String?, context: Int): PostWithComments {
        if (commentId != null) {
            val root = api.get(
                "/comments/$postId/_/$commentId",
                mapOf("sort" to sort.apiValue, "context" to context.coerceIn(0, MAX_CONTEXT).toString()),
            )
            val (post, comments) = RedditJson.postWithComments(root)
            val hasMoreParents = RedditJson.firstCommentParentId(root)?.startsWith("t1_") == true
            return PostWithComments(post, CommentTree.normalizeDepth(comments), hasMoreParents)
        }
        val root = api.get("/comments/$postId", mapOf("sort" to sort.apiValue, "limit" to "200"))
        val (post, comments) = RedditJson.postWithComments(root)
        return PostWithComments(post, comments, suggestedSort = RedditJson.suggestedSort(root))
    }

    // Top-level only (depth 1): the Live sort adds new threads at the top every few seconds.
    override suspend fun newestComments(postId: String, limit: Int): PostWithComments {
        val root = api.get("/comments/$postId", mapOf("sort" to CommentSort.New.apiValue, "limit" to limit.toString(), "depth" to "1"))
        val (post, comments) = RedditJson.postWithComments(root)
        return PostWithComments(post, comments.filterIsInstance<CommentNode.Comment>().map { it.copy(replies = emptyList()) })
    }

    override suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode> {
        if (more.childIds.isEmpty()) {
            // "continue this thread": Reddit wants the parent comment's own permalink instead.
            val parent = more.parentId.removePrefix("t1_")
            val root = api.get("/comments/$postId/_/$parent", mapOf("sort" to sort.apiValue))
            val (_, comments) = RedditJson.postWithComments(root)
            val replies = (comments.firstOrNull() as? CommentNode.Comment)?.replies.orEmpty()
            return replies.map { it.shiftDepth(more.depth - (replies.firstOrNull()?.depth ?: 0)) }
        }
        val root = api.get(
            "/api/morechildren",
            mapOf(
                "api_type" to "json",
                "link_id" to "t3_$postId",
                "children" to more.childIds.take(MAX_MORE_CHILDREN).joinToString(","),
                "sort" to sort.apiValue,
            ),
        )
        return RedditJson.moreChildren(root, baseDepth = more.depth, opAuthor = "")
    }

    override suspend fun vote(target: ContentRef, direction: VoteDirection) {
        api.post("/api/vote", mapOf("id" to target.fullname, "dir" to direction.apiValue.toString()))
    }

    override suspend fun setSaved(target: ContentRef, saved: Boolean) {
        api.post(if (saved) "/api/save" else "/api/unsave", mapOf("id" to target.fullname))
    }

    // Reddit's "other" reason is free text, capped at 100 characters.
    override suspend fun report(target: ContentRef, reason: String) {
        api.post("/api/report", mapOf("api_type" to "json", "thing_id" to target.fullname, "reason" to reason.take(REPORT_REASON_MAX)))
    }

    override suspend fun setHidden(target: ContentRef.Post, hidden: Boolean) {
        api.post(if (hidden) "/api/hide" else "/api/unhide", mapOf("id" to target.fullname))
    }

    // /api/hide takes a comma-separated list of fullnames.
    override suspend fun hideAll(targets: List<ContentRef.Post>) {
        targets.chunked(HIDE_BATCH).forEach { batch ->
            api.post("/api/hide", mapOf("id" to batch.joinToString(",") { it.fullname }))
        }
    }

    override suspend fun resolveShareLink(url: String): String = api.resolveRedirects(url)

    override fun userWebUrl(username: String): String = "https://www.reddit.com/user/$username"

    override suspend fun user(username: String): UserProfile =
        RedditJson.userAbout(api.get("/user/$username/about"))

    override suspend fun userListing(
        username: String,
        section: ProfileSection,
        sort: ProfileSort,
        time: TimeRange?,
        after: String?,
    ): Page<ProfileItem> {
        require(section.isUserListing) { "${section.name} isn't a user listing" }
        if (section.selfOnly && !api.isSignedIn()) throw NotSignedInException()
        val root = api.get(
            "/user/$username/${section.path}",
            mapOf(
                "after" to after,
                "limit" to "50",
                "sort" to sort.apiValue.takeIf { section.sortable },
                "t" to time?.takeIf { section.sortable && sort.supportsTimeRange }?.apiValue,
            ),
        )
        return RedditJson.profileListing(root, hidden = section == ProfileSection.Hidden)
    }

    override suspend fun searchCommunities(query: String): List<Subreddit> {
        if (query.isBlank()) return emptyList()
        val root = api.get("/subreddits/search", mapOf("q" to query, "limit" to "25", "include_over_18" to "on"))
        return RedditJson.subredditListing(root).items
    }

    // Inside a community (or a multireddit's `a+b`) the search is restricted to it; Home, Popular and All search
    // all of Reddit.
    override suspend fun searchPosts(query: String, community: String?, sort: SearchSort, time: TimeRange?, after: String?): Page<Post> {
        val scoped = community?.takeUnless { it.isBlank() || it.lowercase() in SITE_WIDE }
        val root = api.get(
            if (scoped == null) "/search" else "/r/$scoped/search",
            mapOf(
                "q" to query,
                "type" to "link",
                "sort" to sort.apiValue,
                "t" to time?.takeIf { sort.supportsTimeRange }?.apiValue,
                "restrict_sr" to scoped?.let { "on" },
                "include_over_18" to "on",
                "after" to after,
                "limit" to "50",
            ),
        )
        return RedditJson.postListing(root)
    }

    override suspend fun searchUsers(query: String): List<UserProfile> {
        if (query.isBlank()) return emptyList()
        return RedditJson.userListing(api.get("/users/search", mapOf("q" to query, "limit" to "25")))
    }

    // Reddit retired its trending-subreddits list; its "popular communities" listing is the closest it has now.
    override suspend fun trendingCommunities(): List<Subreddit> =
        RedditJson.subredditListing(api.get("/subreddits/popular", mapOf("limit" to TRENDING_LIMIT.toString()))).items

    override suspend fun subscriptions(): List<Subreddit> {
        if (!api.isSignedIn()) return emptyList()
        val all = ArrayList<Subreddit>()
        var after: String? = null
        do {
            val page = RedditJson.subredditListing(api.get("/subreddits/mine/subscriber", mapOf("limit" to "100", "after" to after)))
            all += page.items
            after = page.after
        } while (after != null && all.size < MAX_SUBSCRIPTIONS)
        return all.sortedBy { it.name.lowercase() }
    }

    // `no_profanity`: "Don't show thumbnails or media previews for anything labeled NSFW". Every feed asks, so
    // the answer is kept for the account's token (a new sign-in, a switch or the hourly refresh asks again).
    private var nsfwBlur: Pair<String, Boolean?>? = null

    override suspend fun accountBlursNsfw(): Boolean? {
        val token = api.userToken() ?: return null
        nsfwBlur?.let { (key, value) -> if (key == token) return value }
        val value = ((api.get("/api/v1/me/prefs") as? JsonObject)?.get("no_profanity") as? JsonPrimitive)?.booleanOrNull
        nsfwBlur = token to value
        return value
    }

    override suspend fun community(name: String): CommunityInfo = RedditCommunityJson.about(api.get("/r/$name/about"))

    override suspend fun communityRules(name: String): List<CommunityRule> = RedditCommunityJson.rules(api.get("/r/$name/about/rules"))

    override suspend fun communityModerators(name: String): List<String> =
        RedditCommunityJson.moderators(api.get("/r/$name/about/moderators"))

    override suspend fun setSubscribed(name: String, subscribed: Boolean) {
        val form = buildMap {
            put("action", if (subscribed) "sub" else "unsub")
            put("sr_name", name)
            if (subscribed) put("skip_initial_defaults", "true")
        }
        api.post("/api/subscribe", form)
    }

    override suspend fun multireddits(): List<Multireddit> {
        if (!api.isSignedIn()) return emptyList()
        return RedditCommunityJson.multireddits(api.get("/api/multi/mine"))
    }

    override suspend fun addToMultireddit(multireddit: Multireddit, community: String): Multireddit {
        val model = buildJsonObject { put("name", community) }.toString()
        api.sendForm(HttpMethod.Put, "/api/multi${multiPath(multireddit)}/r/$community", mapOf("model" to model))
        return multireddit.copy(communities = (multireddit.communities + community).distinctBy { it.lowercase() })
    }

    override suspend fun deleteMultireddit(multireddit: Multireddit) {
        api.sendForm(HttpMethod.Delete, "/api/multi${multiPath(multireddit)}")
    }

    /** `/user/me/m/tech/` → `/user/me/m/tech`, as `/api/multi/{multipath}` wants it. */
    private fun multiPath(multireddit: Multireddit): String = "/" + multireddit.path.trim('/')

    override suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment {
        val root = api.post("/api/comment", mapOf("api_type" to "json", "thing_id" to parent.fullname, "text" to markdown))
        return RedditJson.postedComment(root)
    }

    override suspend fun editText(target: ContentRef, markdown: String): String {
        val root = api.post("/api/editusertext", mapOf("api_type" to "json", "thing_id" to target.fullname, "text" to markdown))
        return RedditJson.editedText(root) ?: markdown
    }

    override suspend fun postsByIds(ids: List<String>): List<Post> {
        if (ids.isEmpty()) return emptyList()
        val posts = ids.chunked(INFO_BATCH).flatMap { batch ->
            RedditJson.postListing(api.get("/api/info", mapOf("id" to batch.joinToString(",") { "t3_$it" }))).items
        }.associateBy { it.id }
        return ids.mapNotNull { posts[it] }
    }

    override suspend fun setFollowing(username: String, following: Boolean) {
        api.post(
            "/api/subscribe",
            mapOf("action" to if (following) "sub" else "unsub", "sr_name" to "u_$username", "skip_initial_defaults" to "true"),
        )
    }

    override suspend fun setFriend(username: String, friend: Boolean) {
        val body = buildJsonObject { put(if (friend) "name" else "id", username) }.toString()
        api.sendJson(if (friend) HttpMethod.Put else HttpMethod.Delete, "/api/v1/me/friends/$username", body)
    }

    override suspend fun setBlocked(username: String, blocked: Boolean) {
        if (blocked) {
            api.post("/api/block_user", mapOf("name" to username))
        } else {
            // Unblocking removes the "enemy" relation, which lives on your own account.
            val me = RedditJson.accountFullname(api.get("/api/v1/me"))
            api.post("/api/unfriend", mapOf("name" to username, "type" to "enemy", "container" to me))
        }
    }

    override suspend fun blockedUsers(): List<BlockedUser> {
        if (!api.isSignedIn()) throw NotSignedInException()
        return RedditJson.blockedUsers(api.get("/prefs/blocked"))
    }

    override suspend fun friends(): List<Friend> {
        if (!api.isSignedIn()) throw NotSignedInException()
        return RedditJson.friends(api.get("/api/v1/me/friends"))
    }

    override suspend fun delete(target: ContentRef) {
        api.post("/api/del", mapOf("id" to target.fullname))
    }

    override suspend fun setNsfw(target: ContentRef.Post, nsfw: Boolean) {
        api.post(if (nsfw) "/api/marknsfw" else "/api/unmarknsfw", mapOf("id" to target.fullname))
    }

    override suspend fun setSpoiler(target: ContentRef.Post, spoiler: Boolean) {
        api.post(if (spoiler) "/api/spoiler" else "/api/unspoiler", mapOf("id" to target.fullname))
    }

    // link_flair_v2 / user_flair_v2 share one shape; both 403 where a subreddit hides flair, which reads as "none".
    override suspend fun flairTemplates(community: String, forUser: Boolean): List<FlairTemplate> {
        val sr = PostSubmission.normalizeSubreddit(community)
        val path = if (forUser) "/r/$sr/api/user_flair_v2" else "/r/$sr/api/link_flair_v2"
        return runSuspendCatching { SubmitJson.flairTemplates(api.get(path)) }.getOrDefault(emptyList())
    }

    override suspend fun setPostFlair(target: ContentRef.Post, community: String, template: FlairTemplate) {
        selectFlair(community, "link" to target.fullname, template)
    }

    override suspend fun setUserFlair(community: String, username: String, template: FlairTemplate) {
        selectFlair(community, "name" to username, template)
    }

    private suspend fun selectFlair(community: String, target: Pair<String, String>, template: FlairTemplate) {
        val sr = PostSubmission.normalizeSubreddit(community)
        api.post("/r/$sr/api/selectflair", mapOf("api_type" to "json", target, "flair_template_id" to template.id, "text" to template.text))
    }

    override suspend fun moderatedCommunities(): List<Subreddit> {
        if (!api.isSignedIn()) return emptyList()
        val all = ArrayList<Subreddit>()
        var after: String? = null
        do {
            val page = RedditJson.subredditListing(api.get("/subreddits/mine/moderator", mapOf("limit" to "100", "after" to after)))
            all += page.items
            after = page.after
        } while (after != null && all.size < MAX_SUBSCRIPTIONS)
        return all.sortedBy { it.name.lowercase() }
    }

    override suspend fun submitPost(submission: PostSubmission): String {
        submission.problem?.let { throw IllegalArgumentException("Not ready to submit: $it") }
        val form = buildMap {
            put("api_type", "json")
            put("sr", PostSubmission.normalizeSubreddit(submission.subreddit))
            put("title", submission.title.trim())
            put("nsfw", submission.isNsfw.toString())
            put("spoiler", submission.isSpoiler.toString())
            put("sendreplies", "true")
            put("resubmit", "true")
            when (submission.kind) {
                PostKind.Text -> {
                    put("kind", "self")
                    put("text", submission.body)
                }
                PostKind.Link -> {
                    put("kind", "link")
                    put("url", submission.url.trim())
                }
                // Uploaded to Imgur first, so to Reddit it's a link to the direct image.
                PostKind.Image -> {
                    put("kind", "link")
                    put("url", submission.imageUrl)
                }
                PostKind.Crosspost -> {
                    put("kind", "crosspost")
                    put("crosspost_fullname", requireNotNull(submission.crosspostOf).fullname)
                }
            }
            submission.flair?.let {
                put("flair_id", it.templateId)
                put("flair_text", it.text)
            }
        }
        return RedditJson.submittedPostId(api.post("/api/submit", form))
    }

    private fun CommentNode.shiftDepth(delta: Int): CommentNode = when (this) {
        is CommentNode.More -> copy(depth = depth + delta)
        is CommentNode.Comment -> copy(depth = depth + delta, replies = replies.map { it.shiftDepth(delta) })
    }

    private companion object {
        const val MAX_MORE_CHILDREN = 100
        const val MAX_CONTEXT = 8
        const val MAX_SUBSCRIPTIONS = 1_000
        const val INFO_BATCH = 100
        const val HIDE_BATCH = 50
        const val REPORT_REASON_MAX = 100
        const val TRENDING_LIMIT = 10
        val SITE_WIDE = setOf("all", "popular")
    }
}

/** Reddit blocks keyless reads, so nothing loads (signed in or not) until a client id is entered. */
internal fun redditSetup(credentials: ApiCredentials): SourceSetup =
    if (credentials.hasRedditClient) SourceSetup.Ready else SourceSetup.NotConfigured(listOf(SourceRequirement.ClientId))
