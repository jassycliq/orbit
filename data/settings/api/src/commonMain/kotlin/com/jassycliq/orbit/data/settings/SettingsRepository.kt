package com.jassycliq.orbit.data.settings

import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.core.model.JumpHorizontal
import com.jassycliq.orbit.core.model.JumpMode
import com.jassycliq.orbit.core.model.JumpVertical
import kotlinx.coroutines.flow.Flow

enum class ThemeMode { System, Light, Dark }

/** Apollo's two feed styles: big cards with inline media, or dense rows with a thumbnail. */
enum class PostLayout { Large, Compact }

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.Dark,
    val postLayout: PostLayout = PostLayout.Large,
    val blurNsfw: Boolean = true,
    val blurSpoilers: Boolean = true,
    /**
     * Apollo's "Autoplay GIFs/Videos" (default Always): the most visible feed video and the comments-page
     * header video play inline, muted. Wi-Fi Only autoplays on unmetered networks only.
     */
    val autoplayMedia: AutoplayMode = AutoplayMode.Always,
    /** Apollo's "Show GIF Progress": a thin progress line along inline videos and GIFs. */
    val showMediaProgress: Boolean = true,
)

/** Apollo's General › Comments options. */
data class CommentSettings(
    val showJumpButton: Boolean = true,
    val jumpMode: JumpMode = JumpMode.Threads,
    val jumpHorizontal: JumpHorizontal = JumpHorizontal.Right,
    val jumpVertical: JumpVertical = JumpVertical.Bottom,
    val highlightNewComments: Boolean = true,
    val collapseAutoModerator: Boolean = true,
    val collapseStickied: Boolean = false,
    /** Collapse every top-level thread when a post opens ("Auto Collapse Child Comments"). */
    val autoCollapseChildren: Boolean = false,
)

interface SettingsRepository {
    val credentials: Flow<ApiCredentials>
    val appearance: Flow<AppearanceSettings>
    val comments: Flow<CommentSettings>

    suspend fun updateCredentials(credentials: ApiCredentials)
    suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings)
    suspend fun updateComments(transform: (CommentSettings) -> CommentSettings)
}

/** Remembers when you last opened each post's comments, for highlighting what's new since then. */
interface PostVisitRepository {
    /** Records a visit to [postId] at [nowSeconds] and returns the previous one (null on a first visit). */
    suspend fun recordVisit(postId: String, nowSeconds: Long): Long?
}
