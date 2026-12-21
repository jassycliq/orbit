package com.jassycliq.orbit.data.settings

import com.jassycliq.orbit.core.model.ApiCredentials
import kotlinx.coroutines.flow.Flow

enum class ThemeMode { System, Light, Dark }

/** Apollo's two feed styles: big cards with inline media, or dense rows with a thumbnail. */
enum class PostLayout { Large, Compact }

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.Dark,
    val postLayout: PostLayout = PostLayout.Large,
    val blurNsfw: Boolean = true,
    val blurSpoilers: Boolean = true,
    /** Apollo's "Autoplay GIFs/Videos" (default Always): the most visible feed video plays inline, muted. */
    val autoplayMedia: Boolean = true,
    /** Apollo's "Show GIF Progress": a thin progress line along inline videos and GIFs. */
    val showMediaProgress: Boolean = true,
)

interface SettingsRepository {
    val credentials: Flow<ApiCredentials>
    val appearance: Flow<AppearanceSettings>

    suspend fun updateCredentials(credentials: ApiCredentials)
    suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings)
}
