package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.model.SwipeLayouts
import com.jassycliq.orbit.core.model.SwipeList
import com.jassycliq.orbit.core.model.SwipeSlot
import com.jassycliq.orbit.data.applock.AppLockSettings
import com.jassycliq.orbit.data.applock.LockAvailability
import com.jassycliq.orbit.data.applock.LockDelay
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import org.junit.Test
import org.robolectric.annotation.Config
import com.jassycliq.orbit.core.model.FeedFilters
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.data.settings.ThemeMode
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.runtime.presenter.presenterOf
import com.slack.circuit.runtime.screen.Screen

private val values = SettingsValues(
    appearance = AppearanceSettings(themeMode = ThemeMode.System),
    comments = CommentSettings(),
    feed = FeedSettings(filters = FeedFilters(keywords = listOf("spoiler"), subreddits = listOf("funny"))),
    dynamicColorAvailable = true,
    appLockAvailability = LockAvailability.Available,
    hasBlockedUsersList = true,
    inAppBrowserAvailable = true,
    mediaCacheUsedBytes = 312L * 1024 * 1024,
)

private fun listState(redditKeyConfigured: Boolean = false, query: String = "", selected: Screen? = null) =
    SettingsState(redditKeyConfigured = redditKeyConfigured, selected = selected, query = query, values = values, eventSink = {})

private fun pageState(category: SettingsCategory, inPane: Boolean = false) = SettingsCategoryState(category, inPane, values, eventSink = {})

/** Fills the tablet's detail pane with the real category page. */
private val circuit = Circuit.Builder()
    .addPresenter<SettingsCategoryScreen, SettingsCategoryState> { screen, _, _ -> presenterOf(body = { pageState(screen.category, screen.inPane) }) }
    .addUi<SettingsCategoryScreen, SettingsCategoryState>(content = { state, modifier -> SettingsCategoryUi(state, modifier) })
    .build()

private fun blockedState(names: List<String>) =
    BlockedUsersState(users = names.map { BlockedUser(it) }, refreshing = false, error = null, message = null, eventSink = {})

class SettingsScreenshots : ScreenshotTest() {
    @Test
    fun settings() = snapshot("settings", content = { SettingsUi(listState()) })

    @Test
    fun settingsDark() = snapshot("settings_dark", dark = true, content = { SettingsUi(listState(redditKeyConfigured = true)) })

    /** Search shows the matching settings themselves, grouped by category. */
    @Test
    fun settingsSearch() = snapshot("settings_search", content = { SettingsUi(listState(query = "dark")) })

    @Test
    fun settingsSearchEmpty() = snapshot("settings_search_empty", content = { SettingsUi(listState(query = "zzz")) })

    /** General ends with Check for updates on release builds; its subtitle shows this build's version. */
    @Test
    fun generalPage() = snapshot(
        "settings_general",
        content = { SettingsCategoryUi(pageState(SettingsCategory.General).copy(values = values.copy(updates = UpdateCheckStatus("0.1.42")))) },
    )

    @Test
    fun appearancePage() = snapshot("settings_appearance", content = { SettingsCategoryUi(pageState(SettingsCategory.Appearance)) })

    @Test
    fun postsPage() = snapshot("settings_posts", content = { SettingsCategoryUi(pageState(SettingsCategory.Posts)) })

    @Test
    fun commentsPage() = snapshot("settings_comments", content = { SettingsCategoryUi(pageState(SettingsCategory.Comments)) })

    /** General › Media: autoplay, the viewer's controls, mute and loop options, media cache size and Clear media cache. */
    @Test
    fun mediaPage() = snapshot("settings_media", content = { SettingsCategoryUi(pageState(SettingsCategory.Media)) })

    @Test
    fun filtersPage() = snapshot("settings_filters", content = { SettingsCategoryUi(pageState(SettingsCategory.Filters)) })

    /** Gestures: each list's four slots (Posts' right short swipe changed to Hide), then Restore and Other. */
    @Test
    fun gesturesPage() = snapshot(
        "settings_gestures",
        content = {
            val swipes = SwipeLayouts.Default.with(SwipeList.Posts, SwipeSlot.TrailingShort, SwipeCommand.Hide)
            SettingsCategoryUi(pageState(SettingsCategory.Gestures).copy(values = values.copy(appearance = values.appearance.copy(swipes = swipes))))
        },
    )

    @Test
    fun appLockPage() = snapshot(
        "settings_app_lock",
        content = {
            val lock = AppLockSettings(enabled = true, requireAfter = LockDelay.FiveMinutes)
            SettingsCategoryUi(pageState(SettingsCategory.AppLock).copy(values = values.copy(appLock = lock)))
        },
    )

    /** No screen lock on the phone: the switch is off and says what to set up first. */
    @Test
    fun appLockNotSetUp() = snapshot(
        "settings_app_lock_not_set_up",
        content = { SettingsCategoryUi(pageState(SettingsCategory.AppLock).copy(values = values.copy(appLockAvailability = LockAvailability.NotSetUp))) },
    )

    @Test
    fun blockedUsers() = snapshot("blocked_users", content = { BlockedUsersUi(blockedState(listOf("spammer_bot", "loud_neighbor", "someone@lemmy.world"))) })

    @Test
    fun blockedUsersEmpty() = snapshot("blocked_users_empty", content = { BlockedUsersUi(blockedState(emptyList())) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun blockedUsersTablet() = snapshot("blocked_users_tablet", content = { BlockedUsersUi(blockedState(listOf("spammer_bot", "loud_neighbor"))) })

    /** Tablets show the picked category's page beside the list. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun settingsTablet() = snapshot(
        "settings_tablet",
        content = {
            val state = listState(selected = SettingsCategoryScreen(SettingsCategory.Appearance, inPane = true))
            CircuitCompositionLocals(circuit, content = { SettingsUi(state) })
        },
    )

    @Test
    fun apiKeysEditing() = snapshot("api_keys_editing") {
        ApiKeysUi(
            ApiKeysState(
                draft = ApiCredentials(redditClientId = "my-client-id", redditUserAgent = "android:orbit:0.1 (by u/me)"),
                isDirty = true,
                savedMessage = null,
                eventSink = {},
            ),
        )
    }

    @Test
    fun apiKeysLemmy() = snapshot("api_keys_lemmy") {
        ApiKeysUi(
            ApiKeysState(
                draft = ApiCredentials(source = SourceKind.Lemmy, lemmyInstance = "lemmy.world"),
                isDirty = true,
                savedMessage = null,
                eventSink = {},
            ),
        )
    }

    @Test
    fun apiKeysPieFed() = snapshot("api_keys_piefed") {
        ApiKeysUi(
            ApiKeysState(
                draft = ApiCredentials(source = SourceKind.PieFed, piefedInstance = "piefed.social"),
                isDirty = true,
                savedMessage = null,
                eventSink = {},
            ),
        )
    }
}
