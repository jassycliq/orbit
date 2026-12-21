package com.jassycliq.orbit.feature.link

import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import org.junit.Test

// The resolving state is only LoadingState, whose endless animation never lets Robolectric go idle.
class LinkScreenshots : ScreenshotTest() {
    @Test
    fun failed() = snapshot("link_failed") {
        LinkUi(LinkState(failed = true, externalUrl = null, eventSink = {}))
    }
}
