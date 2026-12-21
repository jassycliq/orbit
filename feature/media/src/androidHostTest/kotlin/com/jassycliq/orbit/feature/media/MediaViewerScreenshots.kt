package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.data.media.MediaError
import com.jassycliq.orbit.data.media.MediaFailure
import com.jassycliq.orbit.feature.media.screen.HostedSource
import org.junit.Test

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
        eventSink = {},
    )
}
