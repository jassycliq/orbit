package com.jassycliq.orbit.feature.media

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject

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
    override fun present(): MediaViewerState =
        MediaViewerState(screen.items, screen.startIndex, hasComments = screen.postId != null) { event ->
            when (event) {
                MediaViewerEvent.Dismiss -> navigator.pop()
                // Apollo's comments button: leave the viewer and open the post.
                MediaViewerEvent.OpenComments -> screen.postId?.let {
                    navigator.pop()
                    navigator.goTo(PostScreen(it))
                }
            }
        }
}
