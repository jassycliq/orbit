package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import org.junit.Test

class SettingsScreenshots : ScreenshotTest() {
    @Test
    fun settings() = snapshot("settings") {
        SettingsUi(
            SettingsState(
                appearance = AppearanceSettings(),
                redditKeyConfigured = false,
                dynamicColorAvailable = true,
                comments = CommentSettings(),
                feed = FeedSettings(),
                eventSink = {},
            ),
        )
    }

    @Test
    fun settingsDark() = snapshot(
        "settings_dark",
        dark = true,
        content = { SettingsUi(SettingsState(appearance = AppearanceSettings(), redditKeyConfigured = true, comments = CommentSettings(), feed = FeedSettings(), eventSink = {})) },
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
