package com.jassycliq.orbit.feature.inbox

import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.ROW_WIDTHS_WINDOW
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.core.screenshots.widthsSnapshot
import org.junit.Test
import org.robolectric.annotation.Config

class InboxScreenshots : ScreenshotTest() {
    private fun inbox(signedIn: Boolean = true): InboxState = InboxState(
        isSignedIn = signedIn,
        box = InboxBox.All,
        items = if (signedIn) Fixtures.inbox else emptyList(),
        unreadCount = 2,
        isLoading = false,
        isRefreshing = false,
        isAppending = false,
        endReached = true,
        error = null,
        replyingTo = null,
        isSendingReply = false,
        selected = null,
        selectedId = null,
        message = null,
        eventSink = {},
    )

    @Test
    fun signedIn() = snapshot("inbox", content = { InboxUi(inbox()) })

    @Test
    fun signedOut() = snapshot("inbox_signed_out", content = { InboxUi(inbox(signedIn = false)) })

    /** Rows with name@instance names from a phone's width down to a split screen's: the age always shows. */
    @Test
    @Config(qualifiers = ROW_WIDTHS_WINDOW)
    fun rowWidths() = widthsSnapshot("inbox_row_widths") {
        Fixtures.inbox.forEach { item ->
            val long = item.copy(author = "${item.author}@lemmy.world", subreddit = item.subreddit?.let { "$it@programming.dev" })
            InboxRow(long, selected = false, twoPane = false, sent = false, onEvent = {})
        }
    }
}
