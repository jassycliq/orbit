package com.jassycliq.orbit.core.model

/**
 * What the active data source can do, so features offer only what works there. Reddit has everything
 * Orbit uses; Lemmy has no friends, user follows, flair or galleries, and only some sorts; a source like
 * Mastodon would also lack communities, titles and scores. A source can also drop features at runtime,
 * such as everything in [SourceFeature.NeedsAccount] while it is read-only.
 *
 * Missing features hide their controls; they never throw from the UI. Sign-in still gates writes the
 * usual way ([SourceFeature.SignIn] present but signed out = prompt to sign in).
 */
data class SourceCapabilities(
    val features: Set<SourceFeature>,
    val feedSorts: List<FeedSort>,
    val commentSorts: List<CommentSort>,
    val profileSorts: List<ProfileSort>,
    val timeRanges: List<TimeRange>,
    val profileSections: List<ProfileSection>,
    val inboxBoxes: List<InboxBox>,
    /** Orders a post search can use, best first (the first is the default). */
    val searchSorts: List<SearchSort> = SearchSort.entries,
    /** How a user signs in to this source. */
    val signIn: SignInMethod = SignInMethod.OAuth,
) {
    operator fun contains(feature: SourceFeature): Boolean = feature in features

    // What item rows, swipes and ••• sheets offer. Each hides its control when false.
    val canVote: Boolean get() = SourceFeature.Vote in features

    /** Downvoting needs voting too; some Lemmy instances turn it off. */
    val canDownvote: Boolean get() = canVote && SourceFeature.Downvote in features
    val canSave: Boolean get() = SourceFeature.Save in features
    val canComment: Boolean get() = SourceFeature.Comment in features

    /** Hiding on the source; Orbit can still hide a post from the current feed without it. */
    val canHide: Boolean get() = SourceFeature.Hide in features
    val canEditOwn: Boolean get() = SourceFeature.EditOwn in features
    val canSubmit: Boolean get() = SourceFeature.Submit in features
    val canCrosspost: Boolean get() = canSubmit && SourceFeature.Crosspost in features
    val canReport: Boolean get() = SourceFeature.Report in features

    /** Marking your own post NSFW / a spoiler from its ••• menu. */
    val canMarkNsfw: Boolean get() = canEditOwn && SourceFeature.MarkNsfw in features
    val canMarkSpoiler: Boolean get() = canEditOwn && SourceFeature.MarkSpoiler in features

    /** Set Flair on your own post, from the community's flair templates. */
    val canSetPostFlair: Boolean get() = canEditOwn && SourceFeature.PostFlair in features

    /** Set User Flair in a community's ••• menu. */
    val canSetUserFlair: Boolean get() = SourceFeature.Communities in features && SourceFeature.UserFlair in features

    /** Settings › Filters & Blocks lists the people you blocked and can unblock them. */
    val hasBlockedUsersList: Boolean get() = SourceFeature.BlockUsers in features && SourceFeature.BlockedUsersList in features

    // The subreddit list, Jump Bar and community ••• menu.
    val canSubscribe: Boolean get() = SourceFeature.Communities in features && SourceFeature.Subscribe in features
    val hasCommunityInfo: Boolean get() = SourceFeature.Communities in features && SourceFeature.CommunityInfo in features
    val hasCommunityRules: Boolean get() = hasCommunityInfo && SourceFeature.CommunityRules in features
    val hasModerators: Boolean get() = hasCommunityInfo && SourceFeature.CommunityModerators in features
    val hasMultireddits: Boolean get() = SourceFeature.Communities in features && SourceFeature.Multireddits in features

    /** The subreddit list's Moderator section: the communities you moderate. */
    val hasModeratedCommunities: Boolean get() = SourceFeature.Communities in features && SourceFeature.ModeratedCommunities in features

    // The Search tab and in-feed search. Community search is always there.
    val canSearchPosts: Boolean get() = SourceFeature.SearchPosts in features && searchSorts.isNotEmpty()
    val canSearchUsers: Boolean get() = SourceFeature.SearchUsers in features
    val hasTrendingCommunities: Boolean get() = SourceFeature.Communities in features && SourceFeature.TrendingCommunities in features

    /** A copy without [removed], e.g. a read-only source dropping its writes. */
    fun without(removed: Collection<SourceFeature>): SourceCapabilities = copy(features = features - removed.toSet())

    companion object {
        /** Everything Orbit supports. A source starts here and removes what it lacks. */
        val All = SourceCapabilities(
            features = SourceFeature.entries.toSet(),
            feedSorts = FeedSort.entries,
            commentSorts = CommentSort.entries,
            profileSorts = ProfileSort.entries,
            timeRanges = TimeRange.entries,
            profileSections = ProfileSection.entries,
            inboxBoxes = InboxBox.entries,
        )
    }
}

/** How a source signs users in. */
enum class SignInMethod {
    /** A consent page in a browser (Reddit). */
    OAuth,

    /** Username and password (plus a 2FA code when the account has one), sent to the source (Lemmy). */
    Password,
}

/** One thing a data source may or may not support. See [SourceCapabilities]. */
enum class SourceFeature {
    /** Signing in at all (a read-only source has none of the writes below either). */
    SignIn,

    /** Several signed-in accounts with a switcher. */
    MultipleAccounts,
    Vote,

    /** Downvotes, which some communities or instances turn off. */
    Downvote,
    Save,
    Hide,
    Comment,

    /** Editing and deleting your own posts and comments. */
    EditOwn,
    Submit,
    ImagePosts,
    Crosspost,
    PostFlair,

    /** Replies, mentions and the unread badge. */
    Inbox,
    PrivateMessages,

    /** Communities with subscriptions (subreddits, Lemmy communities). */
    Communities,

    /** Subscribing to and unsubscribing from communities. */
    Subscribe,

    /** A community's about page: header, sidebar and subscriber count. */
    CommunityInfo,

    /** A community's rules as their own list (Lemmy keeps rules in the sidebar text). */
    CommunityRules,

    /** A community's moderator list. */
    CommunityModerators,

    /** Saved groups of communities shown as one feed (Reddit's multireddits). */
    Multireddits,

    /** Post titles. */
    Titles,

    /** Post and comment scores. */
    Scores,
    Karma,
    Friends,
    FollowUsers,
    BlockUsers,

    /** The list of users you blocked, for Settings › Filters & Blocks (with [BlockUsers] to unblock them). */
    BlockedUsersList,

    /** Reporting posts and comments to the community's moderators. */
    Report,

    /** Short links that need a network lookup before they can be routed (Reddit's `/s/` share links). */
    ShareLinks,

    /** Searching posts, across the source or inside one community (the Search tab and in-feed search). */
    SearchPosts,

    /** Searching users by name. */
    SearchUsers,

    /** A short list of communities that are busy right now, for the Search tab. */
    TrendingCommunities,

    /** Marking your own posts NSFW after posting (with [EditOwn]). */
    MarkNsfw,

    /** Marking your own posts as spoilers after posting (with [EditOwn]). */
    MarkSpoiler,

    /** The communities the signed-in account moderates. */
    ModeratedCommunities,

    /** Picking your own user flair in a community. */
    UserFlair,
    ;

    companion object {
        /** Everything that needs a signed-in account: what a read-only source drops. */
        val NeedsAccount: Set<SourceFeature> = setOf(
            SignIn, MultipleAccounts, Vote, Downvote, Save, Hide, Comment, EditOwn, Submit, ImagePosts, Crosspost,
            PostFlair, Inbox, PrivateMessages, Friends, FollowUsers, BlockUsers, BlockedUsersList, Report, Subscribe, Multireddits,
            MarkNsfw, MarkSpoiler, ModeratedCommunities, UserFlair,
        )
    }
}
