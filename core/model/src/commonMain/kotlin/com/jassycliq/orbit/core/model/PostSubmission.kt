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
    /** Why this can't be submitted yet, or null when it's ready. The composer words it for the user. */
    val problem: SubmissionProblem?
        get() = when {
            subreddit.isBlank() -> SubmissionProblem.NoSubreddit
            title.isBlank() -> SubmissionProblem.NoTitle
            title.length > MAX_TITLE -> SubmissionProblem.TitleTooLong
            kind == PostKind.Link && !url.isHttpUrl() -> SubmissionProblem.BadLink
            kind == PostKind.Image && !imageUrl.isHttpUrl() -> SubmissionProblem.NoImage
            kind == PostKind.Crosspost && !crosspostFullname.startsWith("t3_") -> SubmissionProblem.NoCrosspost
            isFlairRequired && flair == null -> SubmissionProblem.FlairRequired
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

/** What [PostSubmission.problem] can report, in the order it checks. */
enum class SubmissionProblem { NoSubreddit, NoTitle, TitleTooLong, BadLink, NoImage, NoCrosspost, FlairRequired }
