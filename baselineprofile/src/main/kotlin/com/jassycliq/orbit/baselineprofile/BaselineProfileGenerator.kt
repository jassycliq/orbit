package com.jassycliq.orbit.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.uiAutomator
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code Orbit runs on its main paths, so release builds ship it as a baseline profile (compiled ahead
 * of time at install) and, for [startup], as a startup profile (R8 lays those classes out first in classes.dex).
 *
 * Run with `./gradlew :androidApp:generateBaselineProfile` (needs KVM for the managed emulator, or
 * `-Porbit.profiles.connected` with a phone on adb). The feed comes from [LocalLemmy]; if its posts don't show, the
 * run fails rather than recording a profile without them.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    /** Cold start from the launcher to the first frame of the Posts tab. Also the startup profile. */
    @Test
    fun startup() = rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        uiAutomator { waitForLabel(POSTS) }
    }

    /** Every tab, the API keys screen, then a feed: scroll it, play its videos, open a post and scroll its comments. */
    @Test
    fun browse() {
        LocalLemmy(InstrumentationRegistry.getInstrumentation().context.assets).use {
            rule.collect(packageName = PACKAGE) {
                pressHome()
                startActivityAndWait()
                uiAutomator {
                    waitForLabel(POSTS)
                    // Settings has a "Posts" section header too, so leave it through Inbox before tapping Posts.
                    for (tab in listOf(INBOX, SEARCH, PROFILE, SETTINGS, INBOX, POSTS)) tap(tab)
                    openLocalFeed()
                    browseFeed()
                }
            }
        }
    }

    private fun UiAutomatorTestScope.browseFeed() {
        // Slowly, so videos start and stop, then as fast as a thumb goes.
        repeat(6) {
            dragFeed(durationMs = 600)
            Thread.sleep(1_000)
        }
        repeat(4) { dragFeed(durationMs = 100) }
        waitForStableInActiveWindow()
        whileStale { onElement { isScrollable }.fling(Direction.UP) }
        waitForStableInActiveWindow()
        // A title opens its post.
        whileStale { onElement { isPostTitle() }.click() }
        waitForStableInActiveWindow()
        repeat(3) { dragFeed(durationMs = 200) }
        waitForStableInActiveWindow()
        device.pressBack()
        waitForStableInActiveWindow()
    }
}
