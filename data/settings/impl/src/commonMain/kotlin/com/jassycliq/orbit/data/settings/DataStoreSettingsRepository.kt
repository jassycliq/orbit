package com.jassycliq.orbit.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.jassycliq.orbit.core.model.FoldAnimation
import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.core.model.UnmuteVideos
import com.jassycliq.orbit.core.model.MediaCacheSize
import com.jassycliq.orbit.core.model.FeedFilters
import com.jassycliq.orbit.core.model.FeedSortChoice
import com.jassycliq.orbit.core.model.JumpHorizontal
import com.jassycliq.orbit.core.model.JumpMode
import com.jassycliq.orbit.core.model.JumpVertical
import com.jassycliq.orbit.core.model.CollapseTapTarget
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentSortMemory
import com.jassycliq.orbit.core.model.CommentsTheme
import com.jassycliq.orbit.core.model.LongSwipeTrigger
import com.jassycliq.orbit.core.model.SwipeLayouts
import com.jassycliq.orbit.core.model.SwipeList
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.platform.encryptLegacySecrets
import com.jassycliq.orbit.data.platform.open
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@ContributesBinding(AppScope::class)
@SingleIn(AppScope::class)
internal class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val cipher: SecretCipher,
    @AppCoroutineScope appScope: CoroutineScope,
    dispatchers: OrbitDispatchers,
) : SettingsRepository {

    init {
        // Client ids saved before encryption existed are re-written encrypted. A failure is logged by the app
        // scope's handler and retried on the next launch.
        appScope.launch { dataStore.encryptLegacySecrets(cipher, SECRET_KEYS) }
    }

    override val credentials: Flow<ApiCredentials> = dataStore.data.map { prefs ->
        ApiCredentials(
            source = enumOrNull<SourceKind>(prefs[DATA_SOURCE]) ?: SourceKind.Reddit,
            lemmyInstance = prefs[LEMMY_INSTANCE].orEmpty(),
            piefedInstance = prefs[PIEFED_INSTANCE].orEmpty(),
            redditClientId = cipher.open(prefs[REDDIT_CLIENT_ID]).orEmpty(),
            redditRedirectUri = prefs[REDDIT_REDIRECT_URI] ?: ApiCredentials.DEFAULT_REDIRECT_URI,
            redditUserAgent = prefs[REDDIT_USER_AGENT].orEmpty(),
            imgurClientId = cipher.open(prefs[IMGUR_CLIENT_ID]).orEmpty(),
        )
    }.distinctUntilChanged().flowOn(dispatchers.default) // Keystore calls stay off the main thread.

    override val appearance: Flow<AppearanceSettings> = dataStore.data.map { it.appearanceSettings() }.distinctUntilChanged()

    private fun Preferences.appearanceSettings(): AppearanceSettings {
        val d = AppearanceSettings()
        return AppearanceSettings(
            themeMode = enumOrNull<ThemeMode>(this[THEME_MODE]) ?: d.themeMode,
            postLayout = enumOrNull<PostLayout>(this[POST_LAYOUT]) ?: d.postLayout,
            compactThumbnailSize = enumOrNull<ThumbnailSize>(this[COMPACT_THUMB_SIZE]) ?: d.compactThumbnailSize,
            compactThumbnailSide = enumOrNull<RowSide>(this[COMPACT_THUMB_SIDE]) ?: d.compactThumbnailSide,
            compactSelfThumbnails = this[COMPACT_SELF_THUMBS] ?: d.compactSelfThumbnails,
            compactVoteButtons = this[COMPACT_VOTES] ?: d.compactVoteButtons,
            compactVoteSide = enumOrNull<RowSide>(this[COMPACT_VOTE_SIDE]) ?: d.compactVoteSide,
            blurNsfw = this[BLUR_NSFW] ?: d.blurNsfw,
            nsfwBlurFollowsAccount = this[NSFW_BLUR_FOLLOWS_ACCOUNT] ?: d.nsfwBlurFollowsAccount,
            blurSpoilers = this[BLUR_SPOILERS] ?: d.blurSpoilers,
            // Before Wi-Fi Only existed autoplay was an on/off switch; an old "off" reads as Never.
            autoplayMedia = enumOrNull<AutoplayMode>(this[AUTOPLAY_MODE])
                ?: this[AUTOPLAY_MEDIA]?.let { if (it) AutoplayMode.Always else AutoplayMode.Never }
                ?: d.autoplayMedia,
            showMediaProgress = this[SHOW_MEDIA_PROGRESS] ?: d.showMediaProgress,
            dynamicColor = this[DYNAMIC_COLOR] ?: d.dynamicColor,
            pureBlack = this[PURE_BLACK] ?: d.pureBlack,
            commentsTheme = enumOrNull<CommentsTheme>(this[COMMENTS_THEME]) ?: d.commentsTheme,
            longSwipeTrigger = enumOrNull<LongSwipeTrigger>(this[LONG_SWIPE_TRIGGER]) ?: d.longSwipeTrigger,
            disableLeftSwipes = this[DISABLE_LEFT_SWIPES] ?: d.disableLeftSwipes,
            disableRightSwipes = this[DISABLE_RIGHT_SWIPES] ?: d.disableRightSwipes,
            disableNavigationGestures = this[DISABLE_NAV_GESTURES] ?: d.disableNavigationGestures,
            openYouTubeInApp = this[OPEN_YOUTUBE_IN_APP] ?: d.openYouTubeInApp,
            smartRotationLock = this[SMART_ROTATION_LOCK] ?: d.smartRotationLock,
            showControlsWhenOpened = this[SHOW_CONTROLS_WHEN_OPENED] ?: d.showControlsWhenOpened,
            unmuteVideos = enumOrNull<UnmuteVideos>(this[UNMUTE_VIDEOS]) ?: d.unmuteVideos,
            mediaCacheSize = enumOrNull<MediaCacheSize>(this[MEDIA_CACHE_SIZE]) ?: d.mediaCacheSize,
            viewerMuted = this[VIEWER_MUTED] ?: d.viewerMuted,
            loopVideosWithAudio = this[LOOP_VIDEOS_WITH_AUDIO] ?: d.loopVideosWithAudio,
            hapticFeedback = this[HAPTIC_FEEDBACK] ?: d.hapticFeedback,
            swipes = SwipeLayouts.decode(SwipeList.entries.associateWith { this[swipesKey(it)] }),
            openLinksIn = enumOrNull<LinkOpener>(this[OPEN_LINKS_IN]) ?: d.openLinksIn,
            foldAnimation = enumOrNull<FoldAnimation>(this[FOLD_ANIMATION]) ?: d.foldAnimation,
        )
    }

    override val comments: Flow<CommentSettings> = dataStore.data.map { it.commentSettings() }.distinctUntilChanged()

    override suspend fun updateComments(transform: (CommentSettings) -> CommentSettings) {
        dataStore.edit { prefs ->
            val next = transform(prefs.commentSettings())
            prefs[SHOW_JUMP] = next.showJumpButton
            prefs[JUMP_MODE] = next.jumpMode.name
            prefs[JUMP_H] = next.jumpHorizontal.name
            prefs[JUMP_V] = next.jumpVertical.name
            prefs[HIGHLIGHT_NEW] = next.highlightNewComments
            prefs[COLLAPSE_AUTOMOD] = next.collapseAutoModerator
            prefs[COLLAPSE_STICKIED] = next.collapseStickied
            prefs[COLLAPSE_BLOCKED] = next.collapseBlockedUsers
            prefs[AUTO_COLLAPSE_CHILDREN] = next.autoCollapseChildren
            prefs[DEFAULT_COMMENT_SORT] = next.defaultSort.name
            prefs[IGNORE_SUGGESTED_SORT] = next.ignoreSuggestedSort
            prefs[COMMENT_SORT_MEMORY] = next.sortMemory.name
            prefs[COLLAPSE_TAP_TARGET] = next.collapseTapTarget.name
        }
    }

    override val feed: Flow<FeedSettings> = dataStore.data.map { it.feedSettings() }.distinctUntilChanged()

    override suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings) {
        dataStore.edit { prefs ->
            val next = transform(prefs.feedSettings())
            prefs[MARK_READ_ON_SCROLL] = next.markReadOnScroll
            prefs[SHOW_HIDE_READ_BUTTON] = next.showHideReadButton
            prefs[AUTO_HIDE_READ] = next.autoHideRead
            prefs[AUTO_HIDE_READ_OFF_IN_SUBS] = next.autoHideReadOffInSubreddits
            prefs[DEFAULT_SORT] = next.defaultSort.encode()
            prefs[REMEMBER_SUBREDDIT_SORT] = next.rememberSubredditSort
            prefs[HIDE_BARS_ON_SCROLL] = next.hideBarsOnScroll
            prefs[UPVOTE_ON_SAVE] = next.upvoteOnSave
            prefs[LAYOUT_BY_FEED] = next.layoutByFeed.mapTo(HashSet()) { (feed, layout) -> "$feed=${layout.name}" }
            prefs[FILTERED_KEYWORDS] = next.filters.keywords.toSet()
            prefs[FILTERED_SUBREDDITS] = next.filters.subreddits.toSet()
            prefs[EXCLUDE_SUBSCRIPTIONS] = next.excludeSubscriptions
        }
    }

    private fun Preferences.feedSettings(): FeedSettings {
        val d = FeedSettings()
        return FeedSettings(
            markReadOnScroll = this[MARK_READ_ON_SCROLL] ?: d.markReadOnScroll,
            showHideReadButton = this[SHOW_HIDE_READ_BUTTON] ?: d.showHideReadButton,
            autoHideRead = this[AUTO_HIDE_READ] ?: d.autoHideRead,
            autoHideReadOffInSubreddits = this[AUTO_HIDE_READ_OFF_IN_SUBS] ?: d.autoHideReadOffInSubreddits,
            defaultSort = FeedSortChoice.decode(this[DEFAULT_SORT]) ?: d.defaultSort,
            rememberSubredditSort = this[REMEMBER_SUBREDDIT_SORT] ?: d.rememberSubredditSort,
            hideBarsOnScroll = this[HIDE_BARS_ON_SCROLL] ?: d.hideBarsOnScroll,
            upvoteOnSave = this[UPVOTE_ON_SAVE] ?: d.upvoteOnSave,
            layoutByFeed = this[LAYOUT_BY_FEED].orEmpty().mapNotNull { entry ->
                val feed = entry.substringBeforeLast('=', "")
                enumOrNull<PostLayout>(entry.substringAfterLast('=')).takeIf { feed.isNotEmpty() }?.let { feed to it }
            }.toMap(),
            filters = FeedFilters(
                keywords = this[FILTERED_KEYWORDS].orEmpty().sortedWith(String.CASE_INSENSITIVE_ORDER),
                subreddits = this[FILTERED_SUBREDDITS].orEmpty().sortedWith(String.CASE_INSENSITIVE_ORDER),
            ),
            excludeSubscriptions = this[EXCLUDE_SUBSCRIPTIONS] ?: d.excludeSubscriptions,
        )
    }

    private fun Preferences.commentSettings(): CommentSettings {
        val d = CommentSettings()
        return CommentSettings(
            showJumpButton = this[SHOW_JUMP] ?: d.showJumpButton,
            jumpMode = enumOrNull<JumpMode>(this[JUMP_MODE]) ?: d.jumpMode,
            jumpHorizontal = enumOrNull<JumpHorizontal>(this[JUMP_H]) ?: d.jumpHorizontal,
            jumpVertical = enumOrNull<JumpVertical>(this[JUMP_V]) ?: d.jumpVertical,
            highlightNewComments = this[HIGHLIGHT_NEW] ?: d.highlightNewComments,
            collapseAutoModerator = this[COLLAPSE_AUTOMOD] ?: d.collapseAutoModerator,
            collapseStickied = this[COLLAPSE_STICKIED] ?: d.collapseStickied,
            collapseBlockedUsers = this[COLLAPSE_BLOCKED] ?: d.collapseBlockedUsers,
            autoCollapseChildren = this[AUTO_COLLAPSE_CHILDREN] ?: d.autoCollapseChildren,
            defaultSort = enumOrNull<CommentSort>(this[DEFAULT_COMMENT_SORT])?.takeUnless { it == CommentSort.Live } ?: d.defaultSort,
            ignoreSuggestedSort = this[IGNORE_SUGGESTED_SORT] ?: d.ignoreSuggestedSort,
            sortMemory = enumOrNull<CommentSortMemory>(this[COMMENT_SORT_MEMORY]) ?: d.sortMemory,
            collapseTapTarget = enumOrNull<CollapseTapTarget>(this[COLLAPSE_TAP_TARGET]) ?: d.collapseTapTarget,
        )
    }

    private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
        name?.let { n -> enumValues<E>().firstOrNull { it.name == n } }

    override suspend fun updateCredentials(credentials: ApiCredentials) {
        dataStore.edit { prefs ->
            prefs[DATA_SOURCE] = credentials.source.name
            prefs[LEMMY_INSTANCE] = credentials.lemmyInstance.trim()
            prefs[PIEFED_INSTANCE] = credentials.piefedInstance.trim()
            prefs.putSecret(REDDIT_CLIENT_ID, credentials.redditClientId.trim())
            prefs[REDDIT_REDIRECT_URI] = credentials.redditRedirectUri.trim().ifBlank { ApiCredentials.DEFAULT_REDIRECT_URI }
            prefs[REDDIT_USER_AGENT] = credentials.redditUserAgent.trim()
            prefs.putSecret(IMGUR_CLIENT_ID, credentials.imgurClientId.trim())
        }
    }

    override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        dataStore.edit { prefs ->
            val current = prefs.appearanceSettings()
            val next = transform(current)
            prefs[THEME_MODE] = next.themeMode.name
            prefs[POST_LAYOUT] = next.postLayout.name
            prefs[COMPACT_THUMB_SIZE] = next.compactThumbnailSize.name
            prefs[COMPACT_THUMB_SIDE] = next.compactThumbnailSide.name
            prefs[COMPACT_SELF_THUMBS] = next.compactSelfThumbnails
            prefs[COMPACT_VOTES] = next.compactVoteButtons
            prefs[COMPACT_VOTE_SIDE] = next.compactVoteSide.name
            prefs[BLUR_NSFW] = next.blurNsfw
            prefs[NSFW_BLUR_FOLLOWS_ACCOUNT] = next.nsfwBlurFollowsAccount
            prefs[BLUR_SPOILERS] = next.blurSpoilers
            prefs[AUTOPLAY_MODE] = next.autoplayMedia.name
            prefs.remove(AUTOPLAY_MEDIA)
            prefs[SHOW_MEDIA_PROGRESS] = next.showMediaProgress
            prefs[DYNAMIC_COLOR] = next.dynamicColor
            prefs[PURE_BLACK] = next.pureBlack
            prefs[COMMENTS_THEME] = next.commentsTheme.name
            prefs[LONG_SWIPE_TRIGGER] = next.longSwipeTrigger.name
            prefs[DISABLE_LEFT_SWIPES] = next.disableLeftSwipes
            prefs[DISABLE_RIGHT_SWIPES] = next.disableRightSwipes
            prefs[DISABLE_NAV_GESTURES] = next.disableNavigationGestures
            prefs[OPEN_YOUTUBE_IN_APP] = next.openYouTubeInApp
            prefs[SMART_ROTATION_LOCK] = next.smartRotationLock
            prefs[SHOW_CONTROLS_WHEN_OPENED] = next.showControlsWhenOpened
            prefs[UNMUTE_VIDEOS] = next.unmuteVideos.name
            prefs[MEDIA_CACHE_SIZE] = next.mediaCacheSize.name
            prefs[VIEWER_MUTED] = next.viewerMuted
            prefs[LOOP_VIDEOS_WITH_AUDIO] = next.loopVideosWithAudio
            prefs[HAPTIC_FEEDBACK] = next.hapticFeedback
            val swipes = next.swipes.encode()
            SwipeList.entries.forEach { list -> swipes[list]?.let { prefs[swipesKey(list)] = it } ?: prefs.remove(swipesKey(list)) }
            prefs[OPEN_LINKS_IN] = next.openLinksIn.name
            prefs[FOLD_ANIMATION] = next.foldAnimation.name
        }
    }

    private fun MutablePreferences.putSecret(key: Preferences.Key<String>, value: String) {
        if (value.isEmpty()) remove(key) else this[key] = cipher.encrypt(value)
    }

    private companion object {
        val REDDIT_CLIENT_ID = stringPreferencesKey("reddit_client_id")
        val REDDIT_REDIRECT_URI = stringPreferencesKey("reddit_redirect_uri")
        val REDDIT_USER_AGENT = stringPreferencesKey("reddit_user_agent")
        val DATA_SOURCE = stringPreferencesKey("data_source")
        val LEMMY_INSTANCE = stringPreferencesKey("lemmy_instance")
        val PIEFED_INSTANCE = stringPreferencesKey("piefed_instance")
        val IMGUR_CLIENT_ID = stringPreferencesKey("imgur_client_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val POST_LAYOUT = stringPreferencesKey("post_layout")
        val BLUR_NSFW = booleanPreferencesKey("blur_nsfw")
        val BLUR_SPOILERS = booleanPreferencesKey("blur_spoilers")
        val NSFW_BLUR_FOLLOWS_ACCOUNT = booleanPreferencesKey("nsfw_blur_follows_account")
        val COMPACT_THUMB_SIZE = stringPreferencesKey("compact_thumbnail_size")
        val COMPACT_THUMB_SIDE = stringPreferencesKey("compact_thumbnail_side")
        val COMPACT_SELF_THUMBS = booleanPreferencesKey("compact_self_thumbnails")
        val COMPACT_VOTES = booleanPreferencesKey("compact_vote_buttons")
        val COMPACT_VOTE_SIDE = stringPreferencesKey("compact_vote_side")
        /** Legacy on/off autoplay switch, migrated to [AUTOPLAY_MODE] on the next appearance write. */
        val AUTOPLAY_MEDIA = booleanPreferencesKey("autoplay_media")
        val AUTOPLAY_MODE = stringPreferencesKey("autoplay_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val PURE_BLACK = booleanPreferencesKey("pure_black")
        val COMMENTS_THEME = stringPreferencesKey("comments_theme")
        val LONG_SWIPE_TRIGGER = stringPreferencesKey("long_swipe_trigger")
        val DISABLE_LEFT_SWIPES = booleanPreferencesKey("disable_left_swipes")
        val DISABLE_RIGHT_SWIPES = booleanPreferencesKey("disable_right_swipes")
        val DISABLE_NAV_GESTURES = booleanPreferencesKey("disable_navigation_gestures")
        val SHOW_MEDIA_PROGRESS = booleanPreferencesKey("show_media_progress")
        val OPEN_YOUTUBE_IN_APP = booleanPreferencesKey("open_youtube_in_app")
        val SMART_ROTATION_LOCK = booleanPreferencesKey("smart_rotation_lock")
        val SHOW_CONTROLS_WHEN_OPENED = booleanPreferencesKey("show_controls_when_opened")
        val UNMUTE_VIDEOS = stringPreferencesKey("unmute_videos")
        val MEDIA_CACHE_SIZE = stringPreferencesKey("media_cache_size")
        val VIEWER_MUTED = booleanPreferencesKey("viewer_muted")
        val LOOP_VIDEOS_WITH_AUDIO = booleanPreferencesKey("loop_videos_with_audio")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val OPEN_LINKS_IN = stringPreferencesKey("open_links_in")
        val FOLD_ANIMATION = stringPreferencesKey("fold_animation")

        /** One key per list, holding only lists the user changed. */
        fun swipesKey(list: SwipeList) = stringPreferencesKey("swipes_${list.name}") // not-ui-text: preference key
        val SHOW_JUMP = booleanPreferencesKey("comments_show_jump")
        val JUMP_MODE = stringPreferencesKey("comments_jump_mode")
        val JUMP_H = stringPreferencesKey("comments_jump_horizontal")
        val JUMP_V = stringPreferencesKey("comments_jump_vertical")
        val HIGHLIGHT_NEW = booleanPreferencesKey("comments_highlight_new")
        val COLLAPSE_AUTOMOD = booleanPreferencesKey("comments_collapse_automod")
        val COLLAPSE_STICKIED = booleanPreferencesKey("comments_collapse_stickied")
        val COLLAPSE_BLOCKED = booleanPreferencesKey("comments_collapse_blocked")
        val AUTO_COLLAPSE_CHILDREN = booleanPreferencesKey("comments_auto_collapse_children")
        val DEFAULT_COMMENT_SORT = stringPreferencesKey("comments_default_sort")
        val IGNORE_SUGGESTED_SORT = booleanPreferencesKey("comments_ignore_suggested_sort")
        val COMMENT_SORT_MEMORY = stringPreferencesKey("comments_sort_memory")
        val COLLAPSE_TAP_TARGET = stringPreferencesKey("comments_collapse_tap_target")

        val MARK_READ_ON_SCROLL = booleanPreferencesKey("feed_mark_read_on_scroll")
        val SHOW_HIDE_READ_BUTTON = booleanPreferencesKey("feed_show_hide_read_button")
        val AUTO_HIDE_READ = booleanPreferencesKey("feed_auto_hide_read")
        val AUTO_HIDE_READ_OFF_IN_SUBS = booleanPreferencesKey("feed_auto_hide_read_off_in_subreddits")
        val DEFAULT_SORT = stringPreferencesKey("posts_default_sort")
        val REMEMBER_SUBREDDIT_SORT = booleanPreferencesKey("posts_remember_subreddit_sort")
        val HIDE_BARS_ON_SCROLL = booleanPreferencesKey("feed_hide_bars_on_scroll")
        val UPVOTE_ON_SAVE = booleanPreferencesKey("posts_upvote_on_save")
        val LAYOUT_BY_FEED = stringSetPreferencesKey("feed_layout_by_feed")
        val EXCLUDE_SUBSCRIPTIONS = booleanPreferencesKey("feed_exclude_subscriptions")
        val FILTERED_KEYWORDS = stringSetPreferencesKey("filters_keywords")
        val FILTERED_SUBREDDITS = stringSetPreferencesKey("filters_subreddits")

        /** Stored encrypted via [SecretCipher]. */
        val SECRET_KEYS = listOf(REDDIT_CLIENT_ID, IMGUR_CLIENT_ID)
    }
}
