package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.jassycliq.orbit.core.designsystem.theme.isDynamicColorAvailable
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository

/** Everything the settings rows show. [dynamicColorAvailable]: the platform has wallpaper (Material You) colors. */
data class SettingsValues(
    val appearance: AppearanceSettings = AppearanceSettings(),
    val comments: CommentSettings = CommentSettings(),
    val feed: FeedSettings = FeedSettings(),
    val dynamicColorAvailable: Boolean = false,
)

/** The stored settings, as presenters read them. */
@Composable
internal fun SettingsRepository.collectValues(): SettingsValues {
    val appearance by appearance.collectAsState(AppearanceSettings())
    val comments by comments.collectAsState(CommentSettings())
    val feed by feed.collectAsState(FeedSettings())
    return SettingsValues(appearance, comments, feed, isDynamicColorAvailable)
}
