package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun posterlessVideosOfferTheirFileForAFrame() {
        val video = Media.Video("https://media.example/v.mp4", null, 0, 0, posterUrl = null, isGif = false)
        assertEquals(MediaStill.VideoFrame("https://media.example/v.mp4"), video.posterlessStill())
        assertNull(video.copy(posterUrl = "poster.jpg").posterlessStill())
        assertNull(image.posterlessStill())
        val hosted = Media.Hosted("https://redgifs.com/watch/cat", MediaHost.RedGifs, "cat", previewUrl = null, width = 0, height = 0)
        assertEquals(MediaStill.HostedCover(HostedMedia(MediaHost.RedGifs, "cat")), hosted.posterlessStill())
        assertNull(hosted.copy(previewUrl = "cover.jpg").posterlessStill())
        assertNull(Media.None.posterlessStill())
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

    @Test
    fun videosAndAnimatedImagesPlayInline() {
        assertTrue(Media.Video("u", null, 1, 1, null, isGif = false).playsInline())
        assertTrue(image.copy(animated = true).playsInline())
        assertFalse(image.playsInline())
        assertFalse(Media.Gallery(listOf(image.copy(animated = true))).playsInline())
    }

    @Test
    fun rowThumbnailIsWhatTheViewerOpensOn() {
        val gallery = Media.Gallery(listOf(Media.Image("https://img/1.jpg", 0, 0), Media.Image("https://img/2.jpg", 0, 0)))
        // A source thumbnail that's a different picture (a collage) loses to the media's own first image.
        assertEquals("https://img/1.jpg", gallery.rowThumbnailUrl("https://img/collage.webp"))
        assertEquals("https://img/p.jpg", Media.Image("https://img/full.jpg", 1, 1, previewUrl = "https://img/p.jpg").rowThumbnailUrl("https://img/t.jpg"))
        // A link keeps the source's thumbnail; a posterless video falls back to it.
        assertEquals("https://img/t.jpg", Media.Link("https://site", "https://img/og.jpg").rowThumbnailUrl("https://img/t.jpg"))
        assertEquals("https://img/t.jpg", Media.Video("https://v.mp4", null, 0, 0, null, false).rowThumbnailUrl("https://img/t.jpg"))
        assertNull(Media.None.rowThumbnailUrl(null))
    }
}
