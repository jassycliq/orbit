package com.jassycliq.orbit.screenshots

import com.jassycliq.orbit.feature.link.LinkState
import com.jassycliq.orbit.feature.link.LinkUi
import org.junit.Test

// The resolving state is only LoadingState, whose endless animation never lets Robolectric go idle.
class LinkScreenshots : ScreenshotTest() {
    @Test
    fun failed() = snapshot("link_failed") {
        LinkUi(LinkState(failed = true, externalUrl = null, eventSink = {}))
    }
}
