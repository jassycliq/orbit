package com.jassycliq.orbit.data.settings.testing

import com.jassycliq.orbit.data.settings.CommentSortMemoryRepository
import com.jassycliq.orbit.data.settings.CommunityPrefsRepository
import com.jassycliq.orbit.data.settings.PostVisitRepository
import com.jassycliq.orbit.data.settings.ReadHistoryRepository
import com.jassycliq.orbit.data.settings.SavedCategoryRepository
import com.jassycliq.orbit.data.settings.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.ContributesTo

/**
 * Hands every AppScope test graph that has this module on its classpath the in-memory repositories. Bound here
 * rather than with `@ContributesBinding`, which (with `metro.generateContributionProviders`) would hide the
 * concrete types: tests ask their graph for those to set values on them.
 */
@ContributesTo(AppScope::class)
@BindingContainer
interface InMemorySettingsBindings {
    @Binds val InMemorySettingsRepository.bindSettings: SettingsRepository

    @Binds val InMemoryReadHistoryRepository.bindReadHistory: ReadHistoryRepository

    @Binds val InMemorySavedCategoryRepository.bindSavedCategories: SavedCategoryRepository

    @Binds val InMemoryCommunityPrefsRepository.bindCommunityPrefs: CommunityPrefsRepository

    @Binds val InMemoryCommentSortMemoryRepository.bindCommentSorts: CommentSortMemoryRepository

    @Binds val InMemoryPostVisitRepository.bindPostVisits: PostVisitRepository
}
