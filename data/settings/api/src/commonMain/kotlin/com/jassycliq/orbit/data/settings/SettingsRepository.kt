package com.jassycliq.orbit.data.settings

import com.jassycliq.orbit.core.model.FoldAnimation
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.core.model.CollapseTapTarget
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentSortMemory
import com.jassycliq.orbit.core.model.CommentsTheme
import com.jassycliq.orbit.core.model.FeedFilters
import com.jassycliq.orbit.core.model.FeedSortChoice
import com.jassycliq.orbit.core.model.JumpHorizontal
import com.jassycliq.orbit.core.model.JumpMode
import com.jassycliq.orbit.core.model.JumpVertical
import com.jassycliq.orbit.core.model.LongSwipeTrigger
import com.jassycliq.orbit.core.model.SwipeLayouts
import com.jassycliq.orbit.core.model.UnmuteVideos
import com.jassycliq.orbit.core.model.MediaCacheSize
import kotlinx.coroutines.flow.Flow

enum class ThemeMode { System, Light, Dark }

/** Apollo's two feed styles: big cards with inline media, or dense rows with a thumbnail. */
enum class PostLayout { Large, Compact }

/** Apollo's Compact Posts "Thumbnail Size". */
enum class ThumbnailSize { Small, Large }

/** Which side of a compact row something sits on (thumbnail, vote buttons). */
enum class RowSide { Left, Right }

/** Apollo's "Open Links in": an in-app browser tab (Custom Tabs on Android) or the default browser app. */
enum class LinkOpener { InApp, Browser }

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.Dark,
    /**
     * Material You colors from the wallpaper (Android 12+). Off by default so the Orbit palette shows;
     * votes, swipe actions and thread rails keep Orbit's colors either way.
     */
    val dynamicColor: Boolean = false,
    /** Apollo's "Pure Black" dark mode: true black surfaces for OLED screens. */
    val pureBlack: Boolean = false,
    /** Apollo's separate Comments Theme: the colors of the comment depth rails. */
    val commentsTheme: CommentsTheme = CommentsTheme.Spectrum,
    val postLayout: PostLayout = PostLayout.Large,
    /** Apollo's Compact Posts "Thumbnail Size" (default Small). */
    val compactThumbnailSize: ThumbnailSize = ThumbnailSize.Small,
    /** Apollo's Compact Posts "Thumbnail Position" (default Left). */
    val compactThumbnailSide: RowSide = RowSide.Left,
    /** Compact rows show a text icon in the thumbnail spot for self posts. */
    val compactSelfThumbnails: Boolean = false,
    /** Compact rows show up/down vote buttons beside the post. */
    val compactVoteButtons: Boolean = false,
    /** Which side the compact vote buttons sit on (default Right). */
    val compactVoteSide: RowSide = RowSide.Right,
    val blurNsfw: Boolean = true,
    /**
     * NSFW blur follows the signed-in account's own preference where the source shares it; [blurNsfw] applies
     * signed out and on sources that don't.
     */
    val nsfwBlurFollowsAccount: Boolean = true,
    val blurSpoilers: Boolean = true,
    /**
     * Apollo's "Autoplay GIFs/Videos" (default Always): the most visible feed video and the comments-page
     * header video play inline, muted. Wi-Fi Only autoplays on unmetered networks only.
     */
    val autoplayMedia: AutoplayMode = AutoplayMode.Always,
    /** Apollo's "Show GIF Progress": a thin progress line along inline videos and GIFs. */
    val showMediaProgress: Boolean = true,
    /** Apollo's Gestures › "Long Swipe Trigger Point". */
    val longSwipeTrigger: LongSwipeTrigger = LongSwipeTrigger.Normal,
    /** Apollo's Gestures › Posts / Comments / Inbox / Profile: what each swipe slot does, per list. */
    val swipes: SwipeLayouts = SwipeLayouts.Default,
    /**
     * Apollo's Gestures › "Disable Left Swipes": rows drop their left (rightward-drag) actions, so a rightward
     * swipe anywhere goes back instead.
     */
    val disableLeftSwipes: Boolean = false,
    /** Apollo's "Disable Right Swipes": rows drop their right actions, so a leftward swipe anywhere goes forward. */
    val disableRightSwipes: Boolean = false,
    /** Apollo's "Disable Navigation Gestures": no full-width back/forward swipes; system back still works. */
    val disableNavigationGestures: Boolean = false,
    /** Apollo's "Open Videos in YouTube App": YouTube links hand off to the YouTube app instead of the browser. */
    val openYouTubeInApp: Boolean = true,
    /**
     * Apollo's "Smart Rotation Lock": on phones the app stays in portrait, except the media viewer, which
     * follows the device into landscape.
     */
    val smartRotationLock: Boolean = false,
    /** Apollo's "Show Controls When Opened": the viewer opens with its chrome and video controls showing. */
    val showControlsWhenOpened: Boolean = true,
    /** Apollo's "Unmute Videos When Opened" (default Remember, which uses [viewerMuted]). */
    val unmuteVideos: UnmuteVideos = UnmuteVideos.Remember,
    /** The last mute choice made in the viewer, kept across launches for Unmute Videos When Opened: Remember. */
    val viewerMuted: Boolean = false,
    /** How much disk the media cache (pictures, GIFs, videos; every feed, post and the viewer) may use. */
    val mediaCacheSize: MediaCacheSize = MediaCacheSize.Default,
    /** Apollo's "Loop Videos with Audio"; GIFs and silent videos always loop. */
    val loopVideosWithAudio: Boolean = true,
    /** Apollo's General › Other "Haptic Feedback": the taps felt on votes, swipe thresholds, long-presses and toggles. */
    val hapticFeedback: Boolean = true,
    /** Apollo's General › "Open Links in" (default the in-app browser). */
    val openLinksIn: LinkOpener = LinkOpener.InApp,
    /** How the layout changes when you fold or unfold the phone. */
    val foldAnimation: FoldAnimation = FoldAnimation.SlideOpen,
)

/** Apollo's Mark Read / Hiding Posts and General › Other feed options, plus per-subreddit post size and filters. */
data class FeedSettings(
    /** "Mark Read on Scroll": a post is marked read when its row leaves through the top of the feed. */
    val markReadOnScroll: Boolean = false,
    /** "Show Hide Read Button": a floating button that hides the read posts in the feed. */
    val showHideReadButton: Boolean = false,
    /** "Auto Hide Read Posts": read posts are left out whenever a feed loads or refreshes. */
    val autoHideRead: Boolean = false,
    /** Auto Hide Read's "Disable in Subreddits": only Home, Popular, All and multireddits auto-hide. */
    val autoHideReadOffInSubreddits: Boolean = false,
    /** Apollo's General › Posts "Default Sort" (Best); a source without it uses its first sort. */
    val defaultSort: FeedSortChoice = FeedSortChoice.Default,
    /** "Remember Subreddit Sort": each feed reopens on the sort you last picked there. */
    val rememberSubredditSort: Boolean = false,
    /** "Hide Bars on Scroll": the top bar and the tab bar slide away while scrolling down. */
    val hideBarsOnScroll: Boolean = true,
    /** Apollo's General › Posts "Upvote on Save": saving a post or comment also upvotes it. */
    val upvoteOnSave: Boolean = false,
    /** "Post Size Per Subreddit": feed key (lowercase subreddit, or "home") to its post size. */
    val layoutByFeed: Map<String, PostLayout> = emptyMap(),
    val filters: FeedFilters = FeedFilters(),
    /** "Exclude Subscriptions" / "No Subscribed in All/Popular": Popular and All leave out communities you subscribe to. */
    val excludeSubscriptions: Boolean = false,
) {
    /** The post size for a feed: its own override, else the app-wide default. */
    fun layoutFor(feedKey: String, default: PostLayout): PostLayout = layoutByFeed[feedKey] ?: default

    companion object {
        /** The key a feed's per-subreddit settings are stored under. */
        fun feedKey(subreddit: String?): String = subreddit?.lowercase() ?: "home"
    }
}

/** Apollo's General › Comments options. */
data class CommentSettings(
    val showJumpButton: Boolean = true,
    val jumpMode: JumpMode = JumpMode.Threads,
    val jumpHorizontal: JumpHorizontal = JumpHorizontal.Right,
    val jumpVertical: JumpVertical = JumpVertical.Bottom,
    val highlightNewComments: Boolean = true,
    val collapseAutoModerator: Boolean = true,
    val collapseStickied: Boolean = false,
    /** Apollo's "Blocked Users" comment option (default Collapse): comments by people you blocked start collapsed. */
    val collapseBlockedUsers: Boolean = true,
    /** Collapse every top-level thread when a post opens ("Auto Collapse Child Comments"). */
    val autoCollapseChildren: Boolean = false,
    /** The sort a post opens with when nothing else applies (Apollo: Top). Never Live. */
    val defaultSort: CommentSort = CommentSort.Top,
    /** Skip the subreddit's suggested sort ("Ignore Suggested Sort"). */
    val ignoreSuggestedSort: Boolean = false,
    /** Remember the sort you pick per subreddit (Apollo) or per post. */
    val sortMemory: CommentSortMemory = CommentSortMemory.Subreddit,
    /** Which part of a comment a tap collapses ("Tap to Collapse…"). */
    val collapseTapTarget: CollapseTapTarget = CollapseTapTarget.Both,
)

interface SettingsRepository {
    val credentials: Flow<ApiCredentials>
    val appearance: Flow<AppearanceSettings>
    val comments: Flow<CommentSettings>
    val feed: Flow<FeedSettings>

    suspend fun updateCredentials(credentials: ApiCredentials)
    suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings)
    suspend fun updateComments(transform: (CommentSettings) -> CommentSettings)
    suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings)
}

/**
 * The comment sorts you picked, per subreddit and per post (see [CommentSettings.sortMemory]). Kept per source
 * session, like read history, since community names and post ids only mean something on their own source.
 */
interface CommentSortMemoryRepository {
    suspend fun forSubreddit(name: String): CommentSort?

    suspend fun forPost(postId: String): CommentSort?

    suspend fun rememberForSubreddit(name: String, sort: CommentSort)

    suspend fun rememberForPost(postId: String, sort: CommentSort)
}

/** Remembers when you last opened each post's comments, for highlighting what's new since then. */
interface PostVisitRepository {
    /** Records a visit to [postId] at [nowSeconds] and returns the previous one (null on a first visit). */
    suspend fun recordVisit(postId: String, nowSeconds: Long): Long?
}
