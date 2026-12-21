package com.jassycliq.orbit.feature.media

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals

class ZoomFromThumbnailTest {
    private val container = Size(1000f, 2000f)

    @Test
    fun startsCoveringTheThumbnailAndEndsFitted() {
        // A 2:1 image in a 200x200 square thumbnail at (100, 300): fitted it's 1000x500, so it starts scaled to cover.
        val thumb = Rect(Offset(100f, 300f), Size(200f, 200f))
        val start = zoomFrame(thumb, container, contentAspect = 2f, progress = 0f)
        assertEquals(0.4f, start.scale, 1e-4f)
        assertEquals(thumb.center - Offset(500f, 1000f), start.translation)
        assertEquals(thumb, start.clip)

        val end = zoomFrame(thumb, container, contentAspect = 2f, progress = 1f)
        assertEquals(1f, end.scale, 1e-4f)
        assertEquals(0f, end.translation.getDistance(), 1e-4f)
        assertEquals(Rect(Offset.Zero, container), end.clip)
    }

    @Test
    fun fitsWideAndTallMedia() {
        assertEquals(Size(1000f, 500f), fittedSize(container, 2f))
        assertEquals(Size(500f, 2000f), fittedSize(container, 0.25f))
    }
}
