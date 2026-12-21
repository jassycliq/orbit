package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MediaPreviewTest {
    private val image = Media.Image("https://i.redd.it/full.jpg", width = 1200, height = 600, previewUrl = "https://preview.redd.it/small.jpg")

    @Test
    fun previewPrefersDownsizedImage() {
        assertEquals("https://preview.redd.it/small.jpg", image.previewImageUrl())
        assertEquals("https://i.redd.it/full.jpg", image.copy(previewUrl = null).previewImageUrl())
        assertEquals("https://preview.redd.it/small.jpg", Media.Gallery(listOf(image)).previewImageUrl())
        assertEquals("https://example.com/p.jpg", Media.Link("https://example.com", "https://example.com/p.jpg").previewImageUrl())
        assertNull(Media.None.previewImageUrl())
    }

    @Test
    fun peekUsesFullImageAndSkipsLinks() {
        assertEquals("https://i.redd.it/full.jpg", image.peekImageUrl())
        assertEquals("https://i.redd.it/full.jpg", Media.Gallery(listOf(image)).peekImageUrl())
        assertEquals("poster.jpg", Media.Video("v.mp4", null, 640, 360, "poster.jpg", isGif = false).peekImageUrl())
        assertNull(Media.Link("https://example.com", "https://example.com/p.jpg").peekImageUrl())
        assertNull(Media.Gallery(emptyList()).peekImageUrl())
    }

    @Test
    fun aspectFallsBackToSixteenByNine() {
        assertEquals(2f, image.aspectRatio())
        assertEquals(16f / 9f, Media.Image("u", 0, 0).aspectRatio())
        assertEquals(16f / 9f, Media.Gallery(emptyList()).aspectRatio())
        assertEquals(16f / 9f, Media.None.aspectRatio())
    }
}
