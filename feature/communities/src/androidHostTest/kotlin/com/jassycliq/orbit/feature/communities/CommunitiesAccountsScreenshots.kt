package com.jassycliq.orbit.feature.communities

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.goldenPath
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/** Its own class: with a compose rule present, plain `snapshot` captures miss settled animations (the tab underline). */
class CommunitiesAccountsScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    /** The account card opened: every service's accounts, and Add account. */
    @Test
    fun accountsOpen() = accountsOpen("communities_accounts_open")

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun accountsOpenFoldable() = accountsOpen("communities_accounts_open_foldable")

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun accountsOpenTablet() = accountsOpen("communities_accounts_open_tablet")

    private fun accountsOpen(name: String) {
        compose.setContent {
            OrbitSurface(
                dark = true,
                pureBlack = false,
                content = { CommunitiesUi(communitiesState()) },
            )
        }
        compose.onNodeWithContentDescription("Show accounts").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(goldenPath(name))
    }
}
