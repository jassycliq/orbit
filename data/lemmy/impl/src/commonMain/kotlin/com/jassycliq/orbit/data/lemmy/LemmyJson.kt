package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.core.model.CommentLink
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaLinks
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.UserComment
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Maps Lemmy's API v3 views (`PostView`, `CommentView`, …) to Orbit's models, and PieFed's copies of them:
 * PieFed renames a few fields (a post's `title`, a comment's `body`, a person's `user_name`/`about`, the
 * creator's `user_id`), so those read either name. [baseUrl] is the instance the
 * app talks to (`https://lemmy.world`): people and communities from other instances get `name@host` names,
 * which is also how the API looks them up, and permalinks point at this instance.
 */
internal class LemmyJson(private val baseUrl: String) {

    private val localHost = hostOf(baseUrl)

    fun post(view: JsonObject): Post {
        val post = view.obj("post") ?: JsonObject(emptyMap())
        val counts = view.obj("counts")
        val id = post.long("id") ?: 0
        val url = post.str("url")?.takeIf { it.isNotBlank() }
        val thumbnail = post.str("thumbnail_url")
        val community = view.obj("community")
        val communityName = qualifiedName(community)
        val media = gallery(post)
            ?: media(url, post.str("url_content_type") ?: contentTypeOf(post.str("post_type")), thumbnail, post.obj("image_details"))
        return Post(
            id = id.toString(),
            title = postTitle(post),
            author = qualifiedName(view.obj("creator")),
            subreddit = communityName,
            score = counts?.long("score")?.toInt() ?: 0,
            commentCount = counts?.long("comments")?.toInt() ?: 0,
            createdUtcSeconds = epochSeconds(post.str("published")),
            permalink = "$baseUrl/post/$id",
            url = url ?: "$baseUrl/post/$id",
            domain = url?.let(::hostOf) ?: "self.$communityName",
            selfText = post.str("body").orEmpty(),
            isSelf = url == null,
            isNsfw = post.bool("nsfw") == true || community?.bool("nsfw") == true,
            isSpoiler = false,
            isStickied = post.bool("featured_community") == true || post.bool("featured_local") == true || post.bool("sticky") == true,
            flair = null,
            vote = vote(view),
            isSaved = view.bool("saved") == true,
            // A gallery's thumbnail is PieFed's stitched collage; the first image is what opens in the viewer.
            thumbnailUrl = if (media is Media.Gallery) media.images.first().url else thumbnail,
            media = media,
            upvoteRatio = upvoteRatio(counts?.long("upvotes"), counts?.long("downvotes")),
            editedUtcSeconds = post.str("updated")?.let(::epochSeconds)?.takeIf { it > 0 },
        )
    }

    /** Lemmy reports a hidden post on its view (0.19.4 and later). */
    fun isHidden(view: JsonObject): Boolean = view.bool("hidden") == true

    fun comment(view: JsonObject, depth: Int, replies: List<CommentNode> = emptyList()): CommentNode.Comment {
        val comment = view.obj("comment") ?: JsonObject(emptyMap())
        val creatorId = creatorIdOf(comment)
        return CommentNode.Comment(
            id = (comment.long("id") ?: 0).toString(),
            depth = depth,
            author = qualifiedName(view.obj("creator")),
            body = commentBody(comment),
            score = view.obj("counts")?.long("score")?.toInt() ?: 0,
            createdUtcSeconds = epochSeconds(comment.str("published")),
            isSubmitter = creatorId != null && creatorId == view.obj("post")?.let(::creatorIdOf),
            isStickied = comment.bool("distinguished") == true,
            vote = vote(view),
            isSaved = view.bool("saved") == true,
            flair = null,
            replies = replies,
            permalink = "$baseUrl/comment/${comment.long("id") ?: 0}",
            authorBlocked = view.bool("creator_blocked") == true,
            editedUtcSeconds = comment.str("updated")?.let(::epochSeconds)?.takeIf { it > 0 },
        )
    }

    fun userComment(view: JsonObject): UserComment {
        val comment = view.obj("comment") ?: JsonObject(emptyMap())
        val post = view.obj("post")
        val id = comment.long("id") ?: 0
        return UserComment(
            id = id.toString(),
            author = qualifiedName(view.obj("creator")),
            body = commentBody(comment),
            score = view.obj("counts")?.long("score")?.toInt() ?: 0,
            createdUtcSeconds = epochSeconds(comment.str("published")),
            subreddit = qualifiedName(view.obj("community")),
            postId = (post?.long("id") ?: comment.long("post_id") ?: 0).toString(),
            postTitle = post?.let(::postTitle).orEmpty(),
            permalink = "$baseUrl/comment/$id",
            vote = vote(view),
            isSaved = view.bool("saved") == true,
        )
    }

    /**
     * Builds the comment tree out of Lemmy's flat list. Each comment's `path` (`0.12.34`) lists its
     * ancestors; depths are relative to the shallowest comment returned, and a comment whose parent isn't in
     * the list becomes a root. Where Lemmy has more replies than it sent (past `max_depth`), a "load more"
     * stub points at the comment so [com.jassycliq.orbit.data.source.ContentRepository.moreComments] can fetch them.
     */
    fun commentTree(views: List<JsonObject>): List<CommentNode> {
        if (views.isEmpty()) return emptyList()
        val paths = views.associate { view ->
            val comment = view.obj("comment")
            (comment?.long("id") ?: 0) to comment?.str("path").orEmpty().split('.').drop(1).mapNotNull(String::toLongOrNull)
        }
        val baseLength = paths.values.minOf { it.size }
        val byParent = LinkedHashMap<Long?, MutableList<JsonObject>>()
        views.forEach { view ->
            val id = view.obj("comment")?.long("id") ?: 0
            val path = paths[id].orEmpty()
            val parent = path.getOrNull(path.size - 2)?.takeIf { it in paths }
            byParent.getOrPut(parent) { ArrayList() } += view
        }

        fun build(view: JsonObject): CommentNode.Comment {
            val id = view.obj("comment")?.long("id") ?: 0
            val depth = (paths[id].orEmpty().size - baseLength).coerceAtLeast(0)
            val children = byParent[id].orEmpty().map(::build)
            val loaded = children.sumOf { 1 + it.descendants() }
            val total = view.obj("counts")?.long("child_count")?.toInt() ?: 0
            val replies = if (total > loaded) {
                children + CommentNode.More(id = "$MORE_PREFIX$id", depth = depth + 1, parentId = id.toString(), count = total - loaded, childIds = emptyList())
            } else {
                children
            }
            return comment(view, depth, replies)
        }
        return byParent[null].orEmpty().map(::build)
    }

    fun community(view: JsonObject): Subreddit {
        val community = view.obj("community") ?: JsonObject(emptyMap())
        return Subreddit(
            name = qualifiedName(community),
            title = community.str("title").orEmpty(),
            subscribers = view.obj("counts")?.let { it.long("subscribers") ?: it.long("subscriptions_count") } ?: 0,
            iconUrl = community.str("icon"),
            isNsfw = community.bool("nsfw") == true,
            publicDescription = community.str("description").orEmpty(),
        )
    }

    /** `GetCommunityResponse`: the community view plus its moderators. */
    fun communityInfo(response: JsonObject): CommunityInfo {
        val view = response.obj("community_view") ?: error("Lemmy didn't return this community.")
        val community = view.obj("community") ?: JsonObject(emptyMap())
        return CommunityInfo(
            community = community(view),
            // "Pending" (a remote follow waiting on the other instance) counts: the request is in.
            isSubscribed = view.str("subscribed").let { it == "Subscribed" || it == "Pending" },
            sidebar = community.str("description").orEmpty(),
            bannerUrl = community.str("banner"),
            activeUsers = view.obj("counts")?.long("users_active_day"),
            createdUtc = epochSeconds(community.str("published")),
        )
    }

    /** `GetCommunityResponse.moderators`, as names (`name@host` for remote people). */
    fun moderators(response: JsonObject): List<String> =
        response.arr("moderators").mapNotNull { it.obj("moderator") }.map(::qualifiedName)

    /** `GetPersonDetailsResponse.person_view`. Lemmy has no karma; [UserProfile.postKarma] stays 0. */
    fun profile(personView: JsonObject): UserProfile {
        val person = personView.obj("person") ?: JsonObject(emptyMap())
        return UserProfile(
            name = qualifiedName(person),
            postKarma = 0,
            commentKarma = 0,
            createdUtcSeconds = epochSeconds(person.str("published")),
            iconUrl = person.str("avatar"),
            description = (person.str("bio") ?: person.str("about")).orEmpty(),
            isFriend = false,
            isSuspended = person.bool("banned") == true,
        )
    }

    /** A `CommentReplyView` or `PersonMentionView` as an inbox row (PieFed sends mentions as reply views). */
    fun commentInboxItem(view: JsonObject, mention: Boolean): InboxItem {
        val comment = view.obj("comment") ?: JsonObject(emptyMap())
        val commentId = comment.long("id") ?: 0
        val record = (if (mention) view.obj("person_mention") else null) ?: view.obj("comment_reply")
        val recordId = record?.long("id") ?: 0
        val postId = (view.obj("post")?.long("id") ?: comment.long("post_id") ?: 0).toString()
        val community = qualifiedName(view.obj("community"))
        // A path of 0.<id> is a top-level comment: it answered the post.
        val onPost = comment.str("path").orEmpty().count { it == '.' } <= 1
        return InboxItem(
            id = if (mention) InboxIds.mention(commentId, recordId) else InboxIds.reply(commentId, recordId),
            kind = when {
                mention -> InboxItem.Kind.Mention
                onPost -> InboxItem.Kind.PostReply
                else -> InboxItem.Kind.CommentReply
            },
            author = qualifiedName(view.obj("creator")),
            recipient = null,
            subject = view.obj("post")?.let(::postTitle).orEmpty(),
            body = commentBody(comment),
            subreddit = community,
            postTitle = view.obj("post")?.let(::postTitle),
            createdUtcSeconds = epochSeconds(comment.str("published")),
            isUnread = record?.bool("read") == false,
            score = view.obj("counts")?.long("score")?.toInt() ?: 0,
            vote = vote(view),
            target = CommentLink(community, postId, commentId.toString()),
            threadId = null,
        )
    }

    /** A `PrivateMessageView`. [myPersonId] tells sent messages from received ones. */
    fun messageInboxItem(view: JsonObject, myPersonId: Long?): InboxItem {
        val message = view.obj("private_message") ?: JsonObject(emptyMap())
        val creator = view.obj("creator")
        val recipient = view.obj("recipient")
        val sent = myPersonId != null && creator?.long("id") == myPersonId
        val partnerId = (if (sent) recipient else creator)?.long("id") ?: 0
        return InboxItem(
            id = InboxIds.message(message.long("id") ?: 0, partnerId),
            kind = InboxItem.Kind.Message,
            author = qualifiedName(creator),
            recipient = if (sent) qualifiedName(recipient) else null,
            subject = "",
            body = if (message.bool("deleted") == true) DELETED else message.str("content").orEmpty(),
            subreddit = null,
            postTitle = null,
            createdUtcSeconds = epochSeconds(message.str("published")),
            // Your own messages never count as unread.
            isUnread = !sent && message.bool("read") == false,
            score = 0,
            vote = VoteDirection.None,
            target = null,
            threadId = partnerId.toString(),
        )
    }

    fun isSentBy(view: JsonObject, personId: Long?): Boolean = personId != null && view.obj("creator")?.long("id") == personId

    /** `name` for people and communities on this instance, `name@host` for the rest. */
    /** `/site`'s `my_user.person_blocks` (`{person, target}`, the target being who you blocked). */
    /** `GetSiteResponse.my_user.moderates`: `{ community, moderator }` pairs, A-Z by community. */
    fun moderatedCommunities(site: JsonObject): List<Subreddit> =
        site.obj("my_user")?.arr("moderates").orEmpty()
            .mapNotNull { it as? JsonObject }
            .map(::community)
            .filter { it.name.isNotBlank() }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

    fun blockedUsers(site: JsonObject): List<BlockedUser> =
        site.obj("my_user")?.arr("person_blocks").orEmpty()
            .mapNotNull { (it as? JsonObject)?.obj("target") }
            .map { BlockedUser(qualifiedName(it)) }
            .filter { it.name.isNotBlank() }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

    fun qualifiedName(actor: JsonObject?): String {
        val name = actor?.let(::actorName).orEmpty()
        val host = actor?.str("actor_id")?.let(::hostOf)
        return if (host == null || host == localHost) name else "$name@$host"
    }

    private fun commentBody(comment: JsonObject): String = when {
        comment.bool("deleted") == true -> DELETED
        comment.bool("removed") == true -> REMOVED
        else -> commentText(comment).orEmpty()
    }

    private fun vote(view: JsonObject): VoteDirection = when (view.long("my_vote")) {
        1L -> VoteDirection.Up
        -1L -> VoteDirection.Down
        else -> VoteDirection.None
    }

    /**
     * PieFed's gallery posts (`post_type: "Gallery"`) list their images in `gallery` and link to their own
     * page, so without this they'd be a link to the browser. Entries are image URLs; objects with a `url`
     * (and an optional caption) are read too. PieFed's `thumbnail_url` for these is a collage of the images,
     * so it is never used as an image's preview: the viewer would open on the collage and then swap.
     */
    private fun gallery(post: JsonObject): Media.Gallery? {
        val entries = (post["gallery"] as? JsonArray).orEmpty().mapNotNull { entry ->
            when (entry) {
                is JsonPrimitive -> entry.contentOrNull?.let { it to null }
                is JsonObject -> entry.str("url")?.let { it to (entry.str("caption") ?: entry.str("alt_text")) }
                else -> null
            }
        }.filter { it.first.isNotBlank() }
        if (entries.isEmpty()) return null
        val images = entries.map { (url, _) -> Media.Image(url, 0, 0, animated = MediaLinks.isAnimatedImage(url, null)) }
        val captions = entries.map { it.second }
        return Media.Gallery(images, if (captions.any { it != null }) captions else emptyList())
    }

    /**
     * Lemmy gives a link, its content type when the server fetched it, and a thumbnail; there are no
     * transcodes (PieFed's galleries go through [gallery]), so a GIF stays a GIF file and plays as an animated image. Hosts Orbit's viewer
     * knows (Imgur, RedGIFs, Streamable, Giphy) go through [MediaLinks] like on Reddit.
     */
    private fun media(url: String?, contentType: String?, thumbnail: String?, size: JsonObject?): Media {
        if (url == null) return Media.None
        // PieFed sends the image's size (`image_details`), so the row gets its real aspect ratio.
        val width = size?.long("width")?.toInt() ?: 0
        val height = size?.long("height")?.toInt() ?: 0
        MediaLinks.hosted(url)?.let { return Media.Hosted(url, it.host, it.id, thumbnail, 0, 0) }
        val animated = MediaLinks.isAnimatedImage(url, contentType)
        when (val direct = MediaLinks.direct(url)) {
            is LinkTarget.Image -> return Media.Image(direct.url, width, height, thumbnail, animated)
            is LinkTarget.Video -> return Media.Video(direct.url, null, 0, 0, thumbnail, direct.isGif)
            else -> Unit
        }
        val path = url.substringBefore('?').lowercase()
        return when {
            contentType?.startsWith("image/") == true || IMAGE_EXT.any(path::endsWith) -> Media.Image(url, width, height, thumbnail, animated)
            contentType?.startsWith("video/") == true || VIDEO_EXT.any(path::endsWith) ->
                Media.Video(url, null, 0, 0, thumbnail, isGif = false)
            else -> Media.Link(url, thumbnail)
        }
    }

    internal companion object {
        const val MORE_PREFIX = "more:"
        const val PAGE_PREFIX = "page:"

        // What Reddit shows for the same thing; Lemmy leaves the text to clients.
        private const val DELETED = "[deleted]"
        private const val REMOVED = "[removed]"
        private val IMAGE_EXT = listOf(".jpg", ".jpeg", ".png", ".gif", ".webp", ".avif")
        private val VIDEO_EXT = listOf(".mp4", ".webm", ".mov")

        /** A comment's markdown: Lemmy's `content`, PieFed's `body`. */
        fun commentText(comment: JsonObject): String? = comment.str("content") ?: comment.str("body")

        /** A person's or community's name: Lemmy's `name`, PieFed's `user_name` for people. */
        fun actorName(actor: JsonObject): String? = actor.str("name") ?: actor.str("user_name")

        private fun postTitle(post: JsonObject): String = (post.str("name") ?: post.str("title")).orEmpty()

        private fun creatorIdOf(item: JsonObject): Long? = item.long("creator_id") ?: item.long("user_id")

        /** PieFed says what a post links to (`post_type`) instead of the link's content type. */
        private fun contentTypeOf(postType: String?): String? = when (postType) {
            "Image" -> "image/*"
            "Video" -> "video/*"
            else -> null
        }

        fun hostOf(url: String): String? =
            url.substringAfter("://", "").substringBefore('/').substringBefore('?').lowercase().takeIf { it.isNotEmpty() }

        /** Lemmy and PieFed send vote counts rather than Reddit's ratio; null when nobody has voted. */
        fun upvoteRatio(upvotes: Long?, downvotes: Long?): Float? {
            val up = upvotes ?: return null
            val total = up + (downvotes ?: 0)
            return if (total > 0) up.toFloat() / total else null
        }

        /** Lemmy's timestamps are ISO-8601; older servers leave off the `Z`. */
        @OptIn(ExperimentalTime::class)
        fun epochSeconds(timestamp: String?): Long {
            if (timestamp.isNullOrBlank()) return 0
            val zoned = if (timestamp.endsWith("Z") || timestamp.substringAfter('T').contains('+')) timestamp else timestamp + "Z"
            return runCatching { Instant.parse(zoned).epochSeconds }.getOrDefault(0)
        }

        private fun CommentNode.descendants(): Int = when (this) {
            is CommentNode.More -> 0
            is CommentNode.Comment -> replies.sumOf { if (it is CommentNode.Comment) 1 + it.descendants() else 0 }
        }
    }
}

internal fun JsonElement.obj(key: String): JsonObject? = (this as? JsonObject)?.get(key) as? JsonObject
internal fun JsonElement.arr(key: String): List<JsonObject> = ((this as? JsonObject)?.get(key) as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
internal fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
internal fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
internal fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
