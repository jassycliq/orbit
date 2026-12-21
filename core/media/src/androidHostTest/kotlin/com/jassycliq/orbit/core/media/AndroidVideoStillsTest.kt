package com.jassycliq.orbit.core.media

import coil3.ComponentRegistry
import coil3.request.Options
import com.jassycliq.orbit.core.coil.media3.VideoStill
import com.jassycliq.orbit.core.designsystem.components.VideoFrame
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

internal fun testVideoStreams() = VideoStreams(RuntimeEnvironment.getApplication(), testVideoCache())

@RunWith(RobolectricTestRunner::class)
class AndroidVideoStillsTest {
    @Test
    fun posterlessVideosLoadThroughMedia3() {
        val components = ComponentRegistry.Builder().also(AndroidVideoStills(testVideoStreams())::addTo).build()
        val frame = VideoFrame("https://example.com/clip.mp4")
        assertEquals(VideoStill(frame.url), components.map(frame, Options(RuntimeEnvironment.getApplication())))
    }
}
