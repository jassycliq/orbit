package com.jassycliq.orbit.core.model

/**
 * A new post to submit. Text posts use [body] (may be empty), link posts [url], image posts the
 * already-uploaded [imageUrl], and crossposts [crosspostFullname] (the `t3_` post being shared).
 */
data class PostSubmission(
    val subreddit: String,
    val title: String,
    val kind: PostKind,
    val body: String = "",
    val url: String = "",
    val imageUrl: String = "",
    val crosspostFullname: String = "",
    val isNsfw: Boolean = false,
    val isSpoiler: Boolean = false,
    val flair: PostFlair? = null,
    /** From the subreddit's post requirements; checked here so the composer can say so before Reddit does. */
    val isFlairRequired: Boolean = false,
) {
    /** Why this can't be submitted yet, or null when it's ready. */
    val problem: String?
        get() = when {
            subreddit.isBlank() -> "Choose a subreddit."
            title.isBlank() -> "Add a title."
            title.length > MAX_TITLE -> "Titles can be up to $MAX_TITLE characters."
            kind == PostKind.Link && !url.isHttpUrl() -> "Add a link that starts with http:// or https://."
            kind == PostKind.Image && !imageUrl.isHttpUrl() -> "Add an image."
            kind == PostKind.Crosspost && !crosspostFullname.startsWith("t3_") -> "Pick a post to crosspost."
            isFlairRequired && flair == null -> "r/${normalizeSubreddit(subreddit)} requires flair."
            else -> null
        }

    companion object {
        const val MAX_TITLE = 300

        /** Accepts "r/foo", "/r/foo" or "foo". */
        fun normalizeSubreddit(input: String): String = input.trim().removePrefix("/").removePrefix("r/").trim('/')

        private fun String.isHttpUrl() = startsWith("http://") || startsWith("https://")
    }
}

/**
 * Text, Link and Image are the composer's segmented choices; Crosspost is only reached from a post's
 * menu. Image posts upload to Imgur with the user's own client id and submit the direct link.
 */
enum class PostKind {
    Text,
    Link,
    Image,
    Crosspost,
    ;

    companion object {
        val selectable: List<PostKind> = listOf(Text, Link, Image)
    }
}
