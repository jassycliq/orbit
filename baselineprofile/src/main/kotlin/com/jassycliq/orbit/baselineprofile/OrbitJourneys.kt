package com.jassycliq.orbit.baselineprofile

import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.textAsString

/*
 * Steps the profile journeys and the benchmarks share. They find views by their English labels, so the device must
 * be in English.
 */

internal const val PACKAGE = "com.jassycliq.orbit"
internal const val POSTS = "Posts"
internal const val INBOX = "Inbox"
internal const val SEARCH = "Search"
internal const val PROFILE = "Profile"
internal const val SETTINGS = "Settings"
private const val LATER = "Later"
private const val LAUNCH_TIMEOUT_MS = 60_000L
private const val SHORT_TIMEOUT_MS = 5_000L
private const val POLL_MS = 1_000L
private const val STALE_TRIES = 5

/** Shows [label] as text, or says it: an extended FAB's label is only its content description. */
private fun AccessibilityNodeInfo.isLabelled(label: String): Boolean = textAsString() == label || contentDescription?.toString() == label

/** Taps the view labelled [label] once it shows, closing the update dialog first if it's in the way. */
internal fun UiAutomatorTestScope.tap(label: String) {
    val deadline = System.currentTimeMillis() + LAUNCH_TIMEOUT_MS
    while (true) {
        waitForLabel(label)
        // The view can recompose or move (tab bar animation) between finding and tapping it: look again.
        val tapped = try {
            onElementOrNull(timeoutMs = POLL_MS) { isLabelled(label) }?.click() != null
        } catch (_: StaleObjectException) {
            false
        }
        if (tapped) break
        check(System.currentTimeMillis() < deadline) { "Couldn't tap \"$label\"" }
    }
    waitForStableInActiveWindow()
}

internal fun UiAutomatorTestScope.waitForLabel(label: String) {
    // Release builds check for a newer published APK at launch and offer it in a dialog, which can open a few
    // seconds in. It's its own window, so nothing under it can be found until "Later" closes it (for good).
    val deadline = System.currentTimeMillis() + LAUNCH_TIMEOUT_MS
    while (onElementOrNull(timeoutMs = POLL_MS) { isLabelled(label) } == null) {
        check(System.currentTimeMillis() < deadline) { "\"$label\" never showed" }
        closeUpdateDialog()
    }
    waitForStableInActiveWindow()
}

private fun UiAutomatorTestScope.closeUpdateDialog() {
    // The dialog can recompose between finding the button and tapping it; the next pass retries.
    val later = onElementOrNull(timeoutMs = POLL_MS) { textAsString() == LATER }
    try {
        later?.click()
    } catch (_: StaleObjectException) {
    }
}

/** Finds and uses a view again if it recomposed or moved in between. */
internal fun whileStale(use: () -> Unit) {
    repeat(STALE_TRIES) {
        try {
            return use()
        } catch (_: StaleObjectException) {
        }
    }
    use()
}

/** From the Posts tab: points the app at [LocalLemmy] the first time it runs, then waits for its posts. */
internal fun UiAutomatorTestScope.openLocalFeed() {
    if (onElementOrNull(timeoutMs = SHORT_TIMEOUT_MS) { textAsString() == "Open API keys" } != null) {
        tap("Open API keys")
        tap("Lemmy")
        waitForLabel("Lemmy instance")
        whileStale { onElement { isEditable }.setText(LocalLemmy.URL) }
        tap("Save")
        onElement { textAsString()?.startsWith("Saved") == true }
        device.pressBack()
        waitForStableInActiveWindow()
        // The first back may only have closed the keyboard.
        if (!hasPosts() && onElementOrNull(timeoutMs = POLL_MS) { textAsString() == "Lemmy instance" } != null) device.pressBack()
    }
    val deadline = System.currentTimeMillis() + LAUNCH_TIMEOUT_MS
    while (!hasPosts()) {
        check(System.currentTimeMillis() < deadline) { "The local feed never showed" }
        closeUpdateDialog()
    }
    waitForStableInActiveWindow()
}

private fun UiAutomatorTestScope.hasPosts(): Boolean =
    onElementOrNull(timeoutMs = SHORT_TIMEOUT_MS) { isPostTitle() } != null

internal fun AccessibilityNodeInfo.isPostTitle(): Boolean = textAsString()?.startsWith(LocalLemmy.TITLE) == true

/** One upward drag over the feed, [durationMs] from touch to lift: the slower, the less it flings. */
internal fun UiAutomatorTestScope.dragFeed(durationMs: Int) {
    val x = device.displayWidth / 2
    // UiDevice sends a touch every 5 ms.
    device.swipe(x, device.displayHeight * 7 / 10, x, device.displayHeight * 3 / 10, durationMs / 5)
}
