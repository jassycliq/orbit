package com.jassycliq.orbit.feature.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.media.MediaSaver
import com.jassycliq.orbit.core.media.SaveKind
import com.jassycliq.orbit.core.media.SaveRequest
import com.jassycliq.orbit.core.media.rememberMediaSaver
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@AssistedInject
class MediaViewerPresenter(
    @Assisted private val screen: MediaViewerScreen,
    @Assisted private val navigator: Navigator,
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

        return MediaViewerState(
            items = screen.items,
            startIndex = screen.startIndex,
            hasComments = screen.postId != null,
            isSaving = saving,
            message = message,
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
        saved == items.size -> "Saved!"
        saved > 0 -> "Saved $saved of ${items.size}"
        else -> "Couldn't save" + (lastError?.let { ": $it" } ?: "")
    }
}

internal fun MediaItem.toSaveRequest() = SaveRequest(
    url = url,
    kind = when {
        !isVideo -> SaveKind.Image
        isGif -> SaveKind.Gif
        else -> SaveKind.Video
    },
)

/** The menu label for saving [item]: Apollo's Save Image / Save GIF / Download Video. */
internal fun saveLabel(item: MediaItem): String = when {
    !item.isVideo -> "Save image"
    item.isGif -> "Save GIF"
    else -> "Download video"
}
