package com.jassycliq.orbit.feature.inbox

import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import org.junit.Test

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
}
