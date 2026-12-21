package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.data.media.MediaError
import com.jassycliq.orbit.data.media.MediaFailure
import com.jassycliq.orbit.feature.media.screen.HostedSource
import com.jassycliq.orbit.feature.media.screen.MediaItem
import org.junit.Test
import org.robolectric.annotation.Config

class MediaViewerScreenshots : ScreenshotTest() {
    private val album = HostedSource(MediaHost.ImgurAlbum, "AbC12dE", "https://imgur.com/a/AbC12dE")

    @Test
    fun albumWithoutImgurKey() = snapshot(
        "media_viewer_album_no_key",
        dark = true,
        content = { MediaViewerUi(hostedState(failure = MediaFailure(MediaError.MissingImgurKey, MediaHost.ImgurAlbum))) },
    )

    @Test
    fun removedRedGifs() = snapshot("media_viewer_redgifs_removed") {
        MediaViewerUi(
            hostedState(
                failure = MediaFailure(MediaError.Removed, MediaHost.RedGifs, 404),
                source = HostedSource(MediaHost.RedGifs, "cat", "https://redgifs.com/watch/cat"),
            ),
        )
    }

    private fun hostedState(hostedLoading: Boolean = false, failure: MediaFailure? = null, source: HostedSource = album) = MediaViewerState(
        items = emptyList(),
        startIndex = 0,
        hasComments = true,
        isSaving = false,
        message = null,
        hosted = source,
        hostedLoading = hostedLoading,
        hostedFailure = failure,
        playback = ViewerPlayback(),
        eventSink = {},
    )

    /** Apollo's linked albums: an album opened from a post's self text keeps the post's toolbar. */
    private val linkedAlbum = MediaViewerState(
        items = listOf(
            MediaItem("https://i.imgur.com/one.png", isVideo = false, width = 1600, height = 900),
            MediaItem("https://i.imgur.com/two.png", isVideo = false, width = 1600, height = 900),
        ),
        startIndex = 0,
        hasComments = true,
        isSaving = false,
        message = null,
        playback = ViewerPlayback(),
        linkedPost = Fixtures.post("linked", "Our trip, photos in the album below", score = 4321, comments = 87, vote = VoteDirection.Up),
        eventSink = {},
    )

    @Test
    fun linkedAlbumKeepsPostToolbar() = snapshot("media_viewer_linked_post_toolbar", dark = true, content = { MediaViewerUi(linkedAlbum) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun linkedAlbumKeepsPostToolbarTablet() = snapshot("media_viewer_linked_post_toolbar_tablet", dark = true, content = { MediaViewerUi(linkedAlbum) })
}
