package com.jassycliq.orbit.screenshots

import com.jassycliq.orbit.feature.link.LinkState
import com.jassycliq.orbit.feature.link.LinkUi
import org.junit.Test

class LinkScreenshots : ScreenshotTest() {
    @Test
    fun resolving() = snapshot("link_resolving") {
        LinkUi(LinkState(failed = false, externalUrl = null, eventSink = {}))
    }

    @Test
    fun failed() = snapshot("link_failed") {
        LinkUi(LinkState(failed = true, externalUrl = null, eventSink = {}))
    }
}
