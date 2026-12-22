package com.jassycliq.orbit.feature.settings.screen

import com.jassycliq.orbit.core.navigation.AccountFreeScreen
import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.jassycliq.orbit.core.navigation.PaneContent
import com.jassycliq.orbit.core.navigation.PaneDetailScreen
import com.jassycliq.orbit.core.navigation.PaneListScreen
import com.slack.circuit.runtime.screen.Screen

/** The Settings tab: a short list of categories, each opening its own page (beside the list on wide windows). */
@CommonParcelize
data object SettingsScreen : PaneListScreen, CommonParcelable, AccountFreeScreen {
    override val opensBeside: Set<PaneContent> get() = setOf(PaneContent.Settings)
}

/** The groups Settings splits into, in the order the list shows them (after API keys). */
enum class SettingsCategory { General, Appearance, Posts, Comments, Media, Gestures, Filters, AppLock }

/**
 * One category's settings. [inPane] is true when it fills the detail pane beside the category list, where
 * there's nothing to go back to.
 */
@CommonParcelize
data class SettingsCategoryScreen(val category: SettingsCategory, val inPane: Boolean = false) :
    PaneDetailScreen, CommonParcelable, AccountFreeScreen {
    override val paneContent: PaneContent get() = PaneContent.Settings

    override fun opened(inPane: Boolean): SettingsCategoryScreen = copy(inPane = inPane)
}

/** Bring-your-own keys for every service Orbit talks to. [inPane] as for [SettingsCategoryScreen]. */
@CommonParcelize
data class ApiKeysScreen(val inPane: Boolean = false) : PaneDetailScreen, CommonParcelable, AccountFreeScreen {
    override val paneContent: PaneContent get() = PaneContent.Settings

    override fun opened(inPane: Boolean): ApiKeysScreen = copy(inPane = inPane)
}

/** Apollo's Filters & Blocks › Blocked Users: the people you blocked on the active source, to unblock. */
@CommonParcelize
data object BlockedUsersScreen : Screen, CommonParcelable
