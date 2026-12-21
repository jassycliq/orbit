package com.jassycliq.orbit.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.textAsString
import androidx.test.uiautomator.uiAutomator
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code Orbit runs on its main paths, so release builds ship it as a baseline profile (compiled ahead
 * of time at install) and, for [startup], as a startup profile (R8 lays those classes out first in classes.dex).
 *
 * Run with `./gradlew :androidApp:generateBaselineProfile` (needs KVM for the managed emulator, or
 * `-Porbit.profiles.connected` with a phone on adb). The journeys find views by their English labels, so the
 * device must be in English. Steps that need the network are skipped when the content doesn't load.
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
        uiAutomator { waitForTab(POSTS) }
    }

    /** Every tab, the API keys screen, then a Lemmy feed: scroll it, open a post and scroll its comments. */
    @Test
    fun browse() = rule.collect(packageName = PACKAGE) {
        pressHome()
        startActivityAndWait()
        uiAutomator {
            waitForTab(POSTS)
            // Settings has a "Posts" section header too, so leave it through Inbox before tapping Posts.
            for (tab in listOf(INBOX, SEARCH, PROFILE, SETTINGS, INBOX, POSTS)) tap(tab)
            useLemmy()
            browseFeed()
        }
    }

    /** Taps the view labelled [label] once it shows, closing the update dialog first if it's in the way. */
    private fun UiAutomatorTestScope.tap(label: String) {
        val deadline = System.currentTimeMillis() + LAUNCH_TIMEOUT_MS
        while (true) {
            waitForTab(label)
            // The view can recompose or move (tab bar animation) between finding and tapping it: look again.
            val tapped = try {
                onElementOrNull(timeoutMs = POLL_MS) { textAsString() == label }?.click() != null
            } catch (_: StaleObjectException) {
                false
            }
            if (tapped) break
            check(System.currentTimeMillis() < deadline) { "Couldn't tap \"$label\"" }
        }
        waitForStableInActiveWindow()
    }

    private fun UiAutomatorTestScope.waitForTab(label: String) {
        // Release builds check for a newer published APK at launch and offer it in a dialog, which can open a few
        // seconds in. It's its own window, so nothing under it can be found until "Later" closes it (for good).
        val deadline = System.currentTimeMillis() + LAUNCH_TIMEOUT_MS
        while (onElementOrNull(timeoutMs = POLL_MS) { textAsString() == label } == null) {
            check(System.currentTimeMillis() < deadline) { "\"$label\" never showed" }
            // The dialog can recompose between finding the button and tapping it; the next pass retries.
            val later = onElementOrNull(timeoutMs = POLL_MS) { textAsString() == LATER }
            try {
                later?.click()
            } catch (_: StaleObjectException) {
            }
        }
        waitForStableInActiveWindow()
    }

    /** Points the app at a public Lemmy instance (no account or key needed) the first time it runs. */
    private fun UiAutomatorTestScope.useLemmy() {
        val openKeys = onElementOrNull(timeoutMs = SHORT_TIMEOUT_MS) { textAsString() == "Open API keys" } ?: return
        openKeys.click()
        waitForStableInActiveWindow()
        tap("Lemmy")
        tap("Lemmy instance")
        onElement { className == EDIT_TEXT && isFocused }.setText(LEMMY_INSTANCE)
        onElementOrNull(timeoutMs = SHORT_TIMEOUT_MS) { textAsString() == "Save" }?.click()
        onElementOrNull(timeoutMs = SHORT_TIMEOUT_MS) { textAsString()?.startsWith("Saved") == true }
        device.pressBack()
        waitForStableInActiveWindow()
    }

    private fun UiAutomatorTestScope.browseFeed() {
        val feed = onElementOrNull(timeoutMs = NETWORK_TIMEOUT_MS) { isScrollable } ?: return
        repeat(3) {
            feed.fling(Direction.DOWN)
            waitForStableInActiveWindow()
        }
        feed.fling(Direction.UP)
        waitForStableInActiveWindow()
        // A post's title sits in the left part of its row; the right holds the thumbnail (opens the viewer).
        val bounds = feed.visibleBounds
        device.click(bounds.left + bounds.width() / 4, bounds.top + bounds.height() / 4)
        waitForStableInActiveWindow()
        onElementOrNull(timeoutMs = NETWORK_TIMEOUT_MS) { isScrollable }?.fling(Direction.DOWN)
        waitForStableInActiveWindow()
        device.pressBack()
        waitForStableInActiveWindow()
    }

    private companion object {
        const val PACKAGE = "com.jassycliq.orbit"
        const val LEMMY_INSTANCE = "lemmy.world"
        const val EDIT_TEXT = "android.widget.EditText"
        const val POSTS = "Posts"
        const val INBOX = "Inbox"
        const val SEARCH = "Search"
        const val PROFILE = "Profile"
        const val SETTINGS = "Settings"
        const val LATER = "Later"
        const val LAUNCH_TIMEOUT_MS = 60_000L
        const val NETWORK_TIMEOUT_MS = 20_000L
        const val SHORT_TIMEOUT_MS = 5_000L
        const val POLL_MS = 1_000L
    }
}
