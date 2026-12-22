package com.jassycliq.orbit.core.navigation

/*
 * Shared element keys. A key names one object that appears on two screens (the same image, the same
 * title), so both sides must build it from the same data. They live here, beside the screens, so a feature
 * and the feature it opens can match keys without depending on each other.
 */

/**
 * Something of an item a list opens (a post, a conversation). It flies between the item's row and the pane beside it, and
 * into overlays, but never along with a page that's pushed or popped: the page slides whole, and the pane or page it
 * covers may well show the same item, which would then be on screen twice, one copy turning into the other.
 */
sealed interface OpenedItemKey

/**
 * A post's media: feed and profile thumbnails, the post page's header media and the media viewer.
 * [blurred] media (NSFW/spoiler previews) only matches other blurred media, so a blurred thumbnail never
 * morphs into the revealed image in the viewer; that one crossfades instead. [image] is a picture of an album where each
 * has its own place (the feed's mosaic); the first one also stands for the whole album.
 */
data class PostMediaKey(val postId: String, val blurred: Boolean = false, val image: Int = 0) : OpenedItemKey

/**
 * Media that a comment or a post's text ([ownerId]) links to: where it shows in that text and the media viewer. [index]
 * is its place among the media of the same text, so two comments with the same link, or one with it twice, have their own.
 * [blurred] as in [PostMediaKey].
 */
data class LinkedMediaKey(val ownerId: String, val index: Int, val blurred: Boolean = false) : OpenedItemKey

/**
 * The rest of a post that its row and its page both show, each [part] on its own: the row's scatter to
 * their places on the page. What only one side shows (a row's flair, the page's Save button) has no key.
 * [PostPart.Card] is the whole of it: the row that grows into the page.
 */
data class PostPartKey(val postId: String, val part: PostPart) : OpenedItemKey

enum class PostPart { Card, Title, Community, Author, Age, Stats, Link, Body, Votes, Menu, CommentCount }

/** A subreddit's name: the r/ link or search result you tapped and the title of that subreddit's feed. */
data class SubredditNameKey private constructor(val name: String) {
    companion object {
        /** Reddit names are case-insensitive, and links don't always match the subreddit's own casing. */
        operator fun invoke(name: String): SubredditNameKey = SubredditNameKey(name.lowercase())
    }
}

/** A subreddit's icon: a search result and the subreddit header. */
data class SubredditIconKey(val name: String)

/** A user's name: the u/ link you tapped and the name in that profile's header. */
data class UserNameKey private constructor(val username: String) {
    companion object {
        operator fun invoke(username: String): UserNameKey = UserNameKey(username.lowercase())
    }
}

/** An inbox conversation: its row in the inbox and the message thread it opens. */
data class MessageThreadKey(val id: String) : OpenedItemKey

/** A message thread's subject: its inbox row and the thread's header. */
data class MessageSubjectKey(val id: String) : OpenedItemKey
