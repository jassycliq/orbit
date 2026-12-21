package com.jassycliq.orbit.feature.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.toast_link_copied
import com.jassycliq.orbit.core.designsystem.userMessage
import com.jassycliq.orbit.core.media.MediaSaver
import com.jassycliq.orbit.core.media.message
import com.jassycliq.orbit.core.media.mediaSaveLabel
import com.jassycliq.orbit.core.media.saveAll
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SaveKind
import com.jassycliq.orbit.core.model.SaveRequest
import com.jassycliq.orbit.data.media.MediaError
import com.jassycliq.orbit.data.media.MediaFailure
import com.jassycliq.orbit.data.media.MediaResolveException
import com.jassycliq.orbit.data.media.MediaResolver
import com.jassycliq.orbit.data.media.ResolvedMedia
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.media.screen.HostedSource
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import org.jetbrains.compose.resources.getString

@CircuitInject(MediaViewerScreen::class, AppScope::class)
@Inject
class MediaViewerPresenter(
    private val screen: MediaViewerScreen,
    private val navigator: Navigator,
    private val resolver: MediaResolver,
    private val settings: SettingsRepository,
    private val source: ContentRepository,
    private val saver: MediaSaver,
    private val scopes: PresenterScopes,
) : Presenter<MediaViewerState> {
    @Composable
    override fun present(): MediaViewerState {
        var saving by remember { mutableStateOf(false) } // presenter-state-ok: in flight, cancelled with the screen
        var message by rememberRetained { mutableStateOf<String?>(null) }
        val scope = scopes.rememberScope {
            message = it.userMessage()
            saving = false
        }
        val appearance by settings.appearance.collectAsRetainedState(null)
        val capabilities by source.capabilities.collectAsState()
        var items by rememberRetained { mutableStateOf(screen.items) }
        var hostedFailure by rememberRetained { mutableStateOf<MediaFailure?>(null) }
        var hostedAttempt by rememberRetained { mutableIntStateOf(0) }
        val hosted = screen.hosted
        // Apollo shows Imgur albums, RedGIFs and Streamable natively: look the files up on the host.
        scope.LaunchedEffect(
            hosted,
            hostedAttempt,
            onError = { error ->
                hosted?.let { hostedFailure = (error as? MediaResolveException)?.failure ?: MediaFailure(MediaError.Failed, it.host) }
            },
        ) {
            if (hosted == null || items.isNotEmpty()) return@LaunchedEffect
            hostedFailure = null
            items = resolver.resolve(HostedMedia(hosted.host, hosted.id)).map { it.toMediaItem() }.withCover(hosted)
        }
        // Apollo's linked albums: media opened from a post's self text keeps that post's toolbar.
        var linkedPost by rememberRetained { mutableStateOf<Post?>(null) }
        val linkedPostId = screen.postId?.takeIf { screen.fromPostLink }
        scope.LaunchedEffect(linkedPostId) {
            if (linkedPostId != null && linkedPost == null) linkedPost = source.postsByIds(listOf(linkedPostId)).firstOrNull()
        }
        // Optimistic toolbar edits that roll back if the source refuses them.
        fun editLinkedPost(edit: (Post) -> Post, call: suspend (Post) -> Unit) {
            val before = linkedPost ?: return
            linkedPost = edit(before)
            scope.launch(
                onError = {
                    linkedPost = before
                    message = it.userMessage()
                },
            ) { call(before) }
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
            playback = appearance?.toViewerPlayback(),
            // From a self-text link the comments are the page underneath, so the flick doesn't open a sheet.
            commentsPostId = screen.postId?.takeIf { !screen.fromPostLink },
            linkedPost = linkedPost,
            capabilities = capabilities,
        ) { event ->
            when (event) {
                MediaViewerEvent.Dismiss -> navigator.pop()
                // Apollo's comments button: leave the viewer for the post (or back to it, from a self-text link).
                MediaViewerEvent.OpenComments -> screen.postId?.let {
                    navigator.pop()
                    if (!screen.fromPostLink) navigator.goTo(PostScreen(it))
                }
                is MediaViewerEvent.Save -> if (!saving && event.items.isNotEmpty()) {
                    saving = true
                    scope.launch {
                        message = saver.saveAll(event.items.map { it.toSaveRequest() }).message()
                        saving = false
                    }
                }
                MediaViewerEvent.MessageShown -> message = null
                MediaViewerEvent.RetryHosted -> hostedAttempt++
                is MediaViewerEvent.MuteChosen -> scope.launch { settings.updateAppearance { it.copy(viewerMuted = event.muted) } }
                // Like the Comments button: the viewer closes and the screen opens in the tab underneath.
                is MediaViewerEvent.GoTo -> {
                    navigator.pop()
                    navigator.goTo(event.screen)
                }
                is MediaViewerEvent.VoteLinkedPost -> editLinkedPost(
                    edit = { it.copy(vote = event.direction, score = it.score + it.vote.scoreDeltaTo(event.direction)) },
                    call = { source.vote(it.ref, event.direction) },
                )
                MediaViewerEvent.ToggleSaveLinkedPost -> editLinkedPost(
                    edit = { it.copy(isSaved = !it.isSaved) },
                    call = { source.setSaved(it.ref, !it.isSaved) },
                )
                MediaViewerEvent.LinkCopied -> scope.launch { message = getString(DsRes.string.toast_link_copied) }
            }
        }
    }
}

/** Apollo's General › Media options as the viewer uses them. */
internal fun AppearanceSettings.toViewerPlayback() = ViewerPlayback(
    showControls = showControlsWhenOpened,
    startMuted = unmuteVideos.startsMuted(viewerMuted),
    loopWithAudio = loopVideosWithAudio,
)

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

/**
 * A looked-up video keeps the cover it was opened from as its poster: that picture is already on screen (and
 * flying), while the host's own poster would have to load first.
 */
private fun List<MediaItem>.withCover(hosted: HostedSource): List<MediaItem> {
    val video = singleOrNull()?.takeIf { it.isVideo } ?: return this
    return if (hosted.coverUrl == null) this else listOf(video.copy(posterUrl = hosted.coverUrl))
}

internal fun MediaItem.toSaveRequest() = SaveRequest(url = url, kind = saveKind)

private val MediaItem.saveKind: SaveKind
    get() = when {
        !isVideo -> SaveKind.Image
        isGif -> SaveKind.Gif
        else -> SaveKind.Video
    }

/** The menu label for saving [item]: Apollo's Save Image / Save GIF / Download Video. */
@Composable
internal fun saveLabel(item: MediaItem): String = mediaSaveLabel(item.saveKind)
