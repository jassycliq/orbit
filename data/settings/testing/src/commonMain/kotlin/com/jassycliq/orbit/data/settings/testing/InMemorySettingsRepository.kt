package com.jassycliq.orbit.data.settings.testing

import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Settings that start at their defaults and live as long as the test's graph. Tests set the flows' values directly. */
@Inject
@SingleIn(AppScope::class)
class InMemorySettingsRepository : SettingsRepository {
    override val credentials = MutableStateFlow(ApiCredentials())
    override val appearance = MutableStateFlow(AppearanceSettings())
    override val comments = MutableStateFlow(CommentSettings())
    override val feed = MutableStateFlow(FeedSettings())

    override suspend fun updateCredentials(credentials: ApiCredentials) {
        this.credentials.value = credentials
    }

    override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) = appearance.update(transform)

    override suspend fun updateComments(transform: (CommentSettings) -> CommentSettings) = comments.update(transform)

    override suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings) = feed.update(transform)
}
