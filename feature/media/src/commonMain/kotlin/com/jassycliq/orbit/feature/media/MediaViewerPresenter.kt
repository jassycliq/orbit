package com.jassycliq.orbit.feature.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.toast_saved
import com.jassycliq.orbit.core.media.MediaSaver
import com.jassycliq.orbit.core.media.SaveKind
import com.jassycliq.orbit.core.media.SaveRequest
import com.jassycliq.orbit.core.media.rememberMediaSaver
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.data.media.MediaError
import com.jassycliq.orbit.data.media.MediaFailure
import com.jassycliq.orbit.data.media.MediaResolveException
import com.jassycliq.orbit.data.media.MediaResolver
import com.jassycliq.orbit.data.media.ResolvedMedia
import com.jassycliq.orbit.feature.media.resources.Res
import com.jassycliq.orbit.feature.media.resources.media_download_video
import com.jassycliq.orbit.feature.media.resources.media_save_failed
import com.jassycliq.orbit.feature.media.resources.media_save_failed_reason
import com.jassycliq.orbit.feature.media.resources.media_save_gif
import com.jassycliq.orbit.feature.media.resources.media_save_image
import com.jassycliq.orbit.feature.media.resources.media_saved_some
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@AssistedInject
class MediaViewerPresenter(
    @Assisted private val screen: MediaViewerScreen,
    @Assisted private val navigator: Navigator,
    private val resolver: MediaResolver,
) : Presenter<MediaViewerState> {

    @CircuitInject(MediaViewerScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: MediaViewerScreen, navigator: Navigator): MediaViewerPresenter
    }

    @Composable
    override fun present(): MediaViewerState {
        val scope = rememberCoroutineScope()
        val saver = rememberMediaSaver()
        var saving by remember { mutableStateOf(false) }
        var message by remember { mutableStateOf<String?>(null) }
        var items by rememberRetained { mutableStateOf(screen.items) }
        var hostedFailure by rememberRetained { mutableStateOf<MediaFailure?>(null) }
        var hostedAttempt by rememberRetained { mutableIntStateOf(0) }
        val hosted = screen.hosted
        // Apollo shows Imgur albums, RedGIFs and Streamable natively: look the files up on the host.
        LaunchedEffect(hosted, hostedAttempt) {
            if (hosted == null || items.isNotEmpty()) return@LaunchedEffect
            hostedFailure = null
            try {
                items = resolver.resolve(HostedMedia(hosted.host, hosted.id)).map { it.toMediaItem() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: MediaResolveException) {
                hostedFailure = e.failure
            } catch (e: Exception) {
                hostedFailure = MediaFailure(MediaError.Failed, hosted.host)
            }
        }

        return MediaViewerState(
            items = items,
            startIndex = screen.startIndex,
            hasComments = screen.postId != null,
            isSaving = saving,
            message = message,
            sharedPostId = screen.postId?.takeIf { screen.fromPostMedia },
            hosted = hosted,
            hostedLoading = hosted != null && items.isEmpty() && hostedFailure == null,
            hostedFailure = hostedFailure,
        ) { event ->
            when (event) {
                MediaViewerEvent.Dismiss -> navigator.pop()
                // Apollo's comments button: leave the viewer and open the post.
                MediaViewerEvent.OpenComments -> screen.postId?.let {
                    navigator.pop()
                    navigator.goTo(PostScreen(it))
                }
                is MediaViewerEvent.Save -> if (!saving && event.items.isNotEmpty()) {
                    saving = true
                    scope.launch {
                        message = saveAll(saver, event.items)
                        saving = false
                    }
                }
                MediaViewerEvent.MessageShown -> message = null
                MediaViewerEvent.RetryHosted -> hostedAttempt++
            }
        }
    }
}

/** Saves each item in turn and returns the banner: "Saved!", a partial count, or the failure. */
private suspend fun saveAll(saver: MediaSaver, items: List<MediaItem>): String {
    var lastError: String? = null
    var saved = 0
    for (item in items) {
        try {
            saver.save(item.toSaveRequest())
            saved++
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            lastError = e.message
        }
    }
    return when {
        saved == items.size -> getString(DsRes.string.toast_saved)
        saved > 0 -> getString(Res.string.media_saved_some, saved, items.size)
        else -> lastError?.let { getString(Res.string.media_save_failed_reason, it) } ?: getString(Res.string.media_save_failed)
    }
}

/** Resolved videos play in the viewer; silent ones loop like GIFs. */
internal fun ResolvedMedia.toMediaItem() = MediaItem(
    url = url,
    isVideo = isVideo,
    width = width,
    height = height,
    caption = caption,
    posterUrl = posterUrl,
    isGif = isVideo && !hasSound,
)

internal fun MediaItem.toSaveRequest() = SaveRequest(
    url = url,
    kind = when {
        !isVideo -> SaveKind.Image
        isGif -> SaveKind.Gif
        else -> SaveKind.Video
    },
)

/** The menu label for saving [item]: Apollo's Save Image / Save GIF / Download Video. */
@Composable
internal fun saveLabel(item: MediaItem): String = stringResource(
    when {
        !item.isVideo -> Res.string.media_save_image
        item.isGif -> Res.string.media_save_gif
        else -> Res.string.media_download_video
    },
)
