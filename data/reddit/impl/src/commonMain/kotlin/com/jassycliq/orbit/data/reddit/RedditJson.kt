package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.MediaLinks
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.UserComment
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/**
 * Maps Reddit's "thing" JSON (kind + data) to domain models. Hand-rolled over [JsonElement] because the
 * schema is loose: `replies` is "" or a Listing, `edited` is false or a timestamp, media shapes vary.
 * Expects `raw_json=1` responses (no HTML-escaped URLs).
 */
internal object RedditJson {

    fun postListing(root: JsonElement): Page<Post> {
        val data = root.obj("data") ?: return Page(emptyList(), null)
        val posts = data.arr("children").orEmpty().mapNotNull { child ->
            val obj = child as? JsonObject ?: return@mapNotNull null
            if (obj.str("kind") != "t3") return@mapNotNull null
            obj.obj("data")?.let(::post)
        }
        return Page(posts, data.str("after"))
    }

    fun subredditListing(root: JsonElement): Page<Subreddit> {
        val data = root.obj("data") ?: return Page(emptyList(), null)
        val subs = data.arr("children").orEmpty().mapNotNull { child ->
            val obj = child as? JsonObject ?: return@mapNotNull null
            if (obj.str("kind") != "t5") return@mapNotNull null
            obj.obj("data")?.let(::subreddit)
        }
        return Page(subs, data.str("after"))
    }

    /** User listings (overview, saved…) mix posts (`t3`) and comments (`t1`). */
    fun profileListing(root: JsonElement, hidden: Boolean = false): Page<ProfileItem> {
        val data = root.obj("data") ?: return Page(emptyList(), null)
        val items = data.arr("children").orEmpty().mapNotNull { child ->
            val obj = child as? JsonObject ?: return@mapNotNull null
            val thing = obj.obj("data") ?: return@mapNotNull null
            when (obj.str("kind")) {
                "t3" -> ProfileItem.PostItem(post(thing), isHidden = hidden || thing.bool("hidden") == true)
                "t1" -> ProfileItem.CommentItem(userComment(thing))
                else -> null
            }
        }
        return Page(items, data.str("after"))
    }

    /** `/user/{name}/about` returns a `t2` thing. */
    /** `/users/search`: a listing of accounts (`t2`), each shaped like `/user/{name}/about`'s data. */
    fun userListing(root: JsonElement): List<UserProfile> =
        root.obj("data")?.arr("children").orEmpty().mapNotNull { child ->
            val obj = child as? JsonObject ?: return@mapNotNull null
            if (obj.str("kind") != "t2") return@mapNotNull null
            obj.obj("data")?.takeIf { it.str("name") != null }?.let(::user)
        }

    fun userAbout(root: JsonElement): UserProfile = user(root.obj("data") ?: error("User not found"))

    private fun user(data: JsonObject): UserProfile {
        val suspended = data.bool("is_suspended") ?: false
        return UserProfile(
            name = data.str("name").orEmpty(),
            postKarma = data.int("link_karma") ?: 0,
            commentKarma = data.int("comment_karma") ?: 0,
            createdUtcSeconds = data.long("created_utc") ?: 0,
            iconUrl = (data.str("snoovatar_img")?.takeIf { it.isNotBlank() } ?: data.str("icon_img"))
                ?.takeIf { it.startsWith("http") }
                ?.substringBefore('?'),
            description = data.obj("subreddit")?.str("public_description").orEmpty(),
            isFriend = data.bool("is_friend") ?: false,
            isSuspended = suspended,
            isFollowing = data.obj("subreddit")?.bool("user_is_subscriber") ?: false,
            isBlocked = data.bool("is_blocked") ?: false,
        )
    }

    /** `/api/v1/me` → your account's `t2_` fullname. */
    fun accountFullname(root: JsonElement): String {
        val id = (root as? JsonObject)?.str("id") ?: error("Couldn't read your account id")
        return if (id.startsWith("t2_")) id else "t2_$id"
    }

    /**
     * `/api/v1/me/friends`: a `UserList` thing (`{"data": {"children": [{"name", "date"}]}}`). Older responses
     * wrap it in an array, so take the first element then.
     */
    /** `/prefs/blocked`: a `UserList` like [friends]. */
    fun blockedUsers(root: JsonElement): List<BlockedUser> = friends(root).map { BlockedUser(it.name, it.sinceUtcSeconds) }

    fun friends(root: JsonElement): List<Friend> {
        val list = (root as? JsonArray)?.firstOrNull() ?: root
        val children = list.obj("data")?.arr("children") ?: (list as? JsonObject)?.arr("children")
        return children.orEmpty().mapNotNull { child ->
            val obj = child as? JsonObject ?: return@mapNotNull null
            val name = obj.str("name")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Friend(name = name, sinceUtcSeconds = obj.long("date") ?: 0)
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    private fun userComment(data: JsonObject) = UserComment(
        id = data.str("id").orEmpty(),
        author = data.str("author") ?: "[deleted]",
        body = data.str("body").orEmpty(),
        score = data.int("score") ?: 0,
        createdUtcSeconds = data.long("created_utc") ?: 0,
        subreddit = data.str("subreddit").orEmpty(),
        postId = data.str("link_id").orEmpty().removePrefix("t3_"),
        postTitle = data.str("link_title").orEmpty(),
        permalink = data.str("permalink").orEmpty(),
        vote = vote(data),
        isSaved = data.bool("saved") ?: false,
    )

    /** `/comments/{id}` returns `[postListing, commentListing]`. */
    fun postWithComments(root: JsonElement): Pair<Post, List<CommentNode>> {
        val parts = root.jsonArray
        val post = postListing(parts[0]).items.firstOrNull() ?: error("Post not found")
        val comments = commentChildren(parts.getOrNull(1)?.obj("data")?.arr("children"), depth = 0, opAuthor = post.author)
        return post to comments
    }

    /** The post's `suggested_sort` (a subreddit or post setting), or null when it has none or Orbit lacks it. */
    fun suggestedSort(root: JsonElement): CommentSort? {
        val value = root.jsonArray.getOrNull(0)?.obj("data")?.arr("children")?.firstOrNull()
            ?.let { (it as? JsonObject)?.obj("data")?.str("suggested_sort") }
            ?.takeIf { it.isNotBlank() } ?: return null
        return CommentSort.entries.firstOrNull { it.apiValue == value && it != CommentSort.Live }
            ?: CommentSort.Live.takeIf { value == "live" }
    }

    /** `parent_id` of the first comment in a `/comments/{id}/_/{commentId}` response (`t1_` = not top-level). */
    fun firstCommentParentId(root: JsonElement): String? =
        root.jsonArray.getOrNull(1)?.obj("data")?.arr("children")
            ?.firstOrNull { (it as? JsonObject)?.str("kind") == "t1" }
            ?.let { (it as JsonObject).obj("data")?.str("parent_id") }

    /** `/api/morechildren` returns a flat list; rebuild the tree by parent id. */
    fun moreChildren(root: JsonElement, baseDepth: Int, opAuthor: String): List<CommentNode> {
        val things = root.obj("json")?.obj("data")?.arr("things").orEmpty().mapNotNull { it as? JsonObject }
        val byParent = things.groupBy { it.obj("data")?.str("parent_id").orEmpty() }
        val ids = things.mapNotNull { it.obj("data")?.str("name") }.toSet()

        fun build(thing: JsonObject, depth: Int): CommentNode? {
            val data = thing.obj("data") ?: return null
            val children = byParent[data.str("name").orEmpty()].orEmpty().mapNotNull { build(it, depth + 1) }
            return when (thing.str("kind")) {
                "t1" -> comment(data, depth, opAuthor, replies = children)
                "more" -> more(data, depth)
                else -> null
            }
        }
        return things
            .filter { it.obj("data")?.str("parent_id") !in ids }
            .mapNotNull { build(it, baseDepth) }
    }

    /**
     * `api_type=json` write responses: `{"json": {"errors": [[code, message, field]], "data": {...}}}`.
     * Throws [RedditApiException] with Reddit's own message when there are errors.
     */
    fun checkErrors(root: JsonElement) {
        val errors = root.obj("json")?.arr("errors").orEmpty()
        val first = errors.firstOrNull() as? JsonArray ?: return
        val parts = first.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        val message = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: parts.firstOrNull() ?: "Reddit rejected that."
        throw RedditApiException(400, message.replaceFirstChar { it.uppercase() })
    }

    /** `/api/comment` returns the new comment in `json.data.things`. */
    fun postedComment(root: JsonElement): CommentNode.Comment {
        checkErrors(root)
        val thing = root.obj("json")?.obj("data")?.arr("things")?.firstOrNull() as? JsonObject
        val data = thing?.takeIf { it.str("kind") == "t1" }?.obj("data")
            ?: throw RedditApiException(500, "Reddit didn't return the new comment.")
        return comment(data, depth = 0, opAuthor = "", replies = emptyList())
    }

    /** `/api/editusertext` returns the edited thing; comments carry `body`, posts `selftext`. */
    fun editedText(root: JsonElement): String? {
        checkErrors(root)
        val data = (root.obj("json")?.obj("data")?.arr("things")?.firstOrNull() as? JsonObject)?.obj("data") ?: return null
        return data.str("body") ?: data.str("selftext")
    }

    /** `/api/submit` returns `json.data.id` (or only `name`/`url` for some post types). */
    fun submittedPostId(root: JsonElement): String {
        checkErrors(root)
        val data = root.obj("json")?.obj("data")
        return data?.str("id")
            ?: data?.str("name")?.removePrefix("t3_")
            ?: data?.str("url")?.let { Regex("/comments/([a-z0-9]+)").find(it)?.groupValues?.get(1) }
            ?: throw RedditApiException(500, "Reddit didn't return the new post.")
    }

    private fun commentChildren(children: JsonArray?, depth: Int, opAuthor: String): List<CommentNode> =
        children.orEmpty().mapNotNull { child ->
            val obj = child as? JsonObject ?: return@mapNotNull null
            val data = obj.obj("data") ?: return@mapNotNull null
            when (obj.str("kind")) {
                "t1" -> {
                    val replies = (data["replies"] as? JsonObject)?.obj("data")?.arr("children")
                    comment(data, depth, opAuthor, commentChildren(replies, depth + 1, opAuthor))
                }
                "more" -> more(data, depth)
                else -> null
            }
        }

    private fun comment(data: JsonObject, depth: Int, opAuthor: String, replies: List<CommentNode>) =
        CommentNode.Comment(
            id = data.str("id").orEmpty(),
            depth = data.int("depth") ?: depth,
            author = data.str("author") ?: "[deleted]",
            body = data.str("body").orEmpty(),
            score = data.int("score") ?: 0,
            createdUtcSeconds = data.long("created_utc") ?: 0,
            isSubmitter = data.bool("is_submitter") ?: (data.str("author") == opAuthor),
            isStickied = data.bool("stickied") ?: false,
            vote = vote(data),
            isSaved = data.bool("saved") ?: false,
            flair = data.str("author_flair_text")?.takeIf { it.isNotBlank() },
            replies = replies,
            permalink = data.str("permalink").orEmpty(),
            authorBlocked = data.bool("author_is_blocked") ?: false,
            // `edited` is false, or the edit time in seconds.
            editedUtcSeconds = data.long("edited")?.takeIf { it > 0 },
        )

    private fun more(data: JsonObject, depth: Int) = CommentNode.More(
        id = data.str("id").orEmpty(),
        depth = data.int("depth") ?: depth,
        parentId = data.str("parent_id").orEmpty(),
        count = data.int("count") ?: 0,
        childIds = data.arr("children").orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull },
    )

    fun post(data: JsonObject): Post {
        val url = data.str("url_overridden_by_dest") ?: data.str("url").orEmpty()
        val isSelf = data.bool("is_self") ?: false
        return Post(
            id = data.str("id").orEmpty(),
            title = data.str("title").orEmpty(),
            author = data.str("author") ?: "[deleted]",
            subreddit = data.str("subreddit").orEmpty(),
            score = data.int("score") ?: 0,
            commentCount = data.int("num_comments") ?: 0,
            createdUtcSeconds = data.long("created_utc") ?: 0,
            permalink = data.str("permalink").orEmpty(),
            url = url,
            domain = data.str("domain").orEmpty(),
            selfText = data.str("selftext").orEmpty(),
            isSelf = isSelf,
            isNsfw = data.bool("over_18") ?: false,
            isSpoiler = data.bool("spoiler") ?: false,
            isStickied = data.bool("stickied") ?: false,
            flair = data.str("link_flair_text")?.takeIf { it.isNotBlank() },
            vote = vote(data),
            isSaved = data.bool("saved") ?: false,
            thumbnailUrl = data.str("thumbnail")?.takeIf { it.startsWith("http") },
            media = media(data, url, isSelf),
            upvoteRatio = (data["upvote_ratio"] as? JsonPrimitive)?.doubleOrNull?.toFloat(),
            // Reddit sends `false` for a post that was never edited and the edit time (seconds) otherwise.
            editedUtcSeconds = data.long("edited")?.takeIf { it > 0 },
        )
    }

    fun subreddit(data: JsonObject) = Subreddit(
        name = data.str("display_name").orEmpty(),
        title = data.str("title").orEmpty(),
        subscribers = data.long("subscribers") ?: 0,
        iconUrl = (data.str("community_icon") ?: data.str("icon_img"))
            ?.takeIf { it.startsWith("http") }
            ?.substringBefore('?'),
        isNsfw = data.bool("over18") ?: false,
        publicDescription = data.str("public_description").orEmpty(),
    )

    private fun vote(data: JsonObject): VoteDirection = when ((data["likes"] as? JsonPrimitive)?.booleanOrNull) {
        true -> VoteDirection.Up
        false -> VoteDirection.Down
        null -> VoteDirection.None
    }

    internal fun media(data: JsonObject, url: String, isSelf: Boolean): Media {
        // A crosspost's own url is the original's permalink: its media lives on the original post.
        (data.arr("crosspost_parent_list")?.firstOrNull() as? JsonObject)?.let { parent ->
            return media(parent, parent.str("url").orEmpty(), parent.bool("is_self") ?: false)
        }
        gallery(data)?.let { return it }

        val redditVideo = (data.obj("secure_media") ?: data.obj("media"))?.obj("reddit_video")
        val preview = data.obj("preview")?.arr("images")?.firstOrNull() as? JsonObject
        val previewSource = preview?.obj("source")
        val previewUrl = preview?.let(::bestResolution)

        val hosted = MediaLinks.hosted(url)
        fun hostedMedia(media: HostedMedia) =
            Media.Hosted(url, media.host, media.id, previewUrl, previewSource?.int("width") ?: 0, previewSource?.int("height") ?: 0)
        // Imgur albums load their images from Imgur when opened; Reddit's preview is only the cover.
        if (hosted?.host == MediaHost.ImgurAlbum) return hostedMedia(hosted)
        if (redditVideo != null) {
            return Media.Video(
                url = redditVideo.str("fallback_url").orEmpty(),
                hlsUrl = redditVideo.str("hls_url"),
                width = redditVideo.int("width") ?: 0,
                height = redditVideo.int("height") ?: 0,
                posterUrl = previewUrl,
                isGif = redditVideo.bool("is_gif") ?: false,
            )
        }
        // GIFs hosted on Reddit come with an mp4 variant: play that instead of the heavy GIF.
        preview?.obj("variants")?.obj("mp4")?.obj("source")?.let { mp4 ->
            return Media.Video(
                url = mp4.str("url").orEmpty(),
                hlsUrl = null,
                width = mp4.int("width") ?: 0,
                height = mp4.int("height") ?: 0,
                posterUrl = previewUrl,
                isGif = true,
            )
        }
        if (url.contains("imgur.com") && url.endsWith(".gifv")) {
            return Media.Video(url.removeSuffix(".gifv") + ".mp4", null, 0, 0, previewUrl, isGif = true)
        }
        // Off-site video hosts (RedGIFs, Gfycat, Streamable, Imgur...) come with Reddit's own transcode,
        // so they play natively like v.redd.it instead of falling back to a link card.
        data.obj("preview")?.obj("reddit_video_preview")?.let { transcode ->
            val fallback = transcode.str("fallback_url")
            if (!fallback.isNullOrBlank()) {
                return Media.Video(
                    url = fallback,
                    hlsUrl = transcode.str("hls_url"),
                    width = transcode.int("width") ?: 0,
                    height = transcode.int("height") ?: 0,
                    posterUrl = previewUrl,
                    isGif = transcode.bool("is_gif") ?: false,
                )
            }
        }
        // RedGIFs or Streamable without Reddit's transcode: the viewer asks the host for the video.
        if (hosted != null) return hostedMedia(hosted)
        if (data.str("post_hint") == "image" || IMAGE_EXT.any { url.substringBefore('?').endsWith(it, ignoreCase = true) }) {
            return Media.Image(
                url = url,
                width = previewSource?.int("width") ?: 0,
                height = previewSource?.int("height") ?: 0,
                previewUrl = previewUrl,
                // A GIF without Reddit's mp4 variant (handled above) plays as the GIF file itself.
                animated = MediaLinks.isAnimatedImage(url),
            )
        }
        if (isSelf) return Media.None
        // Imgur pages, Giphy and bare mp4 links map straight to a file.
        val width = previewSource?.int("width") ?: 0
        val height = previewSource?.int("height") ?: 0
        when (val direct = MediaLinks.direct(url)) {
            is LinkTarget.Image -> return Media.Image(direct.url, width, height, previewUrl, MediaLinks.isAnimatedImage(direct.url))
            is LinkTarget.Video -> return Media.Video(direct.url, null, width, height, previewUrl, direct.isGif)
            else -> Unit
        }
        return Media.Link(url, previewUrl)
    }

    private fun gallery(data: JsonObject): Media.Gallery? {
        if (data.bool("is_gallery") != true) return null
        val metadata = data.obj("media_metadata") ?: return null
        val items = data.obj("gallery_data")?.arr("items").orEmpty().mapNotNull { it as? JsonObject }
        val images = ArrayList<Media.Image>()
        val captions = ArrayList<String?>()
        items.forEach { item ->
            val meta = metadata.obj(item.str("media_id").orEmpty()) ?: return@forEach
            if (meta.str("status") != "valid") return@forEach
            val source = meta.obj("s") ?: return@forEach
            // Animated gallery items (`e: AnimatedImage`) have only a `gif` (and `mp4`) link, no `u`.
            val gif = source.str("gif")
            val full = source.str("u") ?: gif ?: return@forEach
            val preview = meta.arr("p").orEmpty().mapNotNull { it as? JsonObject }
                .firstOrNull { (it.int("x") ?: 0) >= PREVIEW_WIDTH }?.str("u")
            val animated = full == gif || meta.str("e") == "AnimatedImage"
            images += Media.Image(full, source.int("x") ?: 0, source.int("y") ?: 0, preview ?: full, animated)
            captions += item.str("caption")
        }
        return if (images.isEmpty()) null else Media.Gallery(images, captions)
    }

    /** Smallest preview at least [PREVIEW_WIDTH] wide (falls back to the source). */
    private fun bestResolution(image: JsonObject): String? {
        val resolutions = image.arr("resolutions").orEmpty().mapNotNull { it as? JsonObject }
        return resolutions.firstOrNull { (it.int("width") ?: 0) >= PREVIEW_WIDTH }?.str("url")
            ?: image.obj("source")?.str("url")
            ?: resolutions.lastOrNull()?.str("url")
    }

    private const val PREVIEW_WIDTH = 640
    private val IMAGE_EXT = listOf(".jpg", ".jpeg", ".png", ".gif", ".webp")

    private fun JsonElement.obj(key: String): JsonObject? = (this as? JsonObject)?.get(key) as? JsonObject
    private fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() }
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
}
