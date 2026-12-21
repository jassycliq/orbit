package com.jassycliq.orbit.core.media

import coil3.ComponentRegistry
import coil3.request.Options
import com.jassycliq.orbit.core.coil.media3.VideoStill
import com.jassycliq.orbit.core.designsystem.components.VideoFrame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

internal fun testSharedSurface(on: MutableStateFlow<Boolean>): SharedSurface {
    val scope = CoroutineScope(Dispatchers.Unconfined) // coroutines-ok: test scope for the app-scoped setting
    return SharedSurface(object : SharedSurfaceSetting { override val enabled = on }, scope)
}

internal fun testVideoStreams() = VideoStreams(RuntimeEnvironment.getApplication(), testVideoCache())

@RunWith(RobolectricTestRunner::class)
class AndroidVideoStillsTest {
    // One image loader lives as long as the app, so the switch has to work without building another.
    @Test
    fun posterlessVideosFollowTheSetting() {
        val on = MutableStateFlow(false)
        val stills = AndroidVideoStills(testVideoStreams(), testSharedSurface(on))
        val components = ComponentRegistry.Builder().also(stills::addTo).build()
        val options = Options(RuntimeEnvironment.getApplication())
        val frame = VideoFrame("https://example.com/clip.mp4")
        assertEquals(frame, components.map(frame, options))
        on.value = true
        assertEquals(VideoStill(frame.url), components.map(frame, options))
    }
}
