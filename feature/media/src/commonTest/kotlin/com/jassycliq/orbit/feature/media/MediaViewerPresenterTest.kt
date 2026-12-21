package com.jassycliq.orbit.feature.media

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.PresenterScopes
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.data.media.MediaError
import com.jassycliq.orbit.data.media.MediaFailure
import com.jassycliq.orbit.data.media.MediaResolveException
import com.jassycliq.orbit.data.media.MediaResolver
import com.jassycliq.orbit.data.media.ResolvedMedia
import com.jassycliq.orbit.feature.media.screen.HostedSource
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.SourceSetup
import com.jassycliq.orbit.core.model.SourceStatus
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UnmuteVideos
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.SettingsRepository
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.media.screen.mediaViewerScreenFor
import com.slack.circuit.test.FakeNavigator
import com.slack.circuit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class MediaViewerPresenterTest {
    private val redGifs = MediaViewerScreen(emptyList(), hosted = HostedSource(MediaHost.RedGifs, "cat", "https://redgifs.com/watch/cat"))

    @Test
    fun hostedMediaLoadsIntoThePager() = runTest {
        val resolver = FakeResolver { listOf(ResolvedMedia("https://media.redgifs.com/Cat.mp4", true, false, 720, 1280, posterUrl = "https://p.jpg")) }
        presenter(redGifs, resolver).test {
            assertTrue(awaitItem().hostedLoading)
            var loaded = awaitItem()
            while (loaded.items.isEmpty()) loaded = awaitItem()
            assertEquals(
                listOf(MediaItem("https://media.redgifs.com/Cat.mp4", isVideo = true, width = 720, height = 1280, posterUrl = "https://p.jpg", isGif = true)),
                loaded.items,
            )
            assertEquals(false, loaded.hostedLoading)
            assertEquals(listOf(HostedMedia(MediaHost.RedGifs, "cat")), resolver.requests)
        }
    }

    @Test
    fun failuresShowAndRetryLooksAgain() = runTest {
        var fail = true
        val resolver = FakeResolver {
            if (fail) throw MediaResolveException(MediaFailure(MediaError.Removed, MediaHost.RedGifs, 404))
            listOf(ResolvedMedia("https://media.redgifs.com/Cat.mp4", true, true, 0, 0))
        }
        presenter(redGifs, resolver).test {
            var failed = awaitItem()
            while (failed.hostedFailure == null) failed = awaitItem()
            assertEquals(MediaFailure(MediaError.Removed, MediaHost.RedGifs, 404), failed.hostedFailure)
            fail = false
            failed.eventSink(MediaViewerEvent.RetryHosted)
            var state = awaitItem()
            while (state.items.isEmpty()) state = awaitItem()
            assertEquals(false, state.items.single().isGif)
            assertEquals(2, resolver.requests.size)
        }
    }

    @Test
    fun mediaSettingsDecideHowTheViewerPlays() = runTest {
        val settings = FakeSettings(AppearanceSettings(showControlsWhenOpened = false, unmuteVideos = UnmuteVideos.Remember, viewerMuted = true, loopVideosWithAudio = false))
        val screen = MediaViewerScreen(listOf(MediaItem("https://v.redd.it/a/DASH_720.mp4", isVideo = true, width = 0, height = 0)))
        presenter(screen, FakeResolver { emptyList() }, settings = settings).test {
            var state = awaitItem()
            while (state.playback == null) state = awaitItem()
            assertEquals(ViewerPlayback(showControls = false, startMuted = true, loopWithAudio = false), state.playback)
            // Unmuting in the viewer is remembered for the next video.
            state.eventSink(MediaViewerEvent.MuteChosen(muted = false))
            while (state.playback?.startMuted != false) state = awaitItem()
            assertEquals(false, settings.appearance.value.viewerMuted)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun alwaysAndNeverIgnoreTheRememberedChoice() {
        assertEquals(false, AppearanceSettings(unmuteVideos = UnmuteVideos.Always, viewerMuted = true).toViewerPlayback().startMuted)
        assertEquals(true, AppearanceSettings(unmuteVideos = UnmuteVideos.Never, viewerMuted = false).toViewerPlayback().startMuted)
    }

    @Test
    fun albumsFromASelfTextLinkKeepThePostToolbar() = runTest {
        val content = FakeContent()
        val screen = mediaViewerScreenFor("https://i.imgur.com/cat.png", linkedPostId = "p1")!!
        val navigator = FakeNavigator(screen)
        presenter(screen, FakeResolver { emptyList() }, content = content, navigator = navigator, dispatcher = UnconfinedTestDispatcher(testScheduler)).test {
            var state = awaitItem()
            while (state.linkedPost == null) state = awaitItem()
            assertEquals(null, state.commentsPostId)
            state.eventSink(MediaViewerEvent.VoteLinkedPost(VoteDirection.Up))
            while (state.linkedPost?.vote != VoteDirection.Up) state = awaitItem()
            assertEquals(11, state.linkedPost?.score)
            // Comments goes back to the post the link was in, rather than opening it again.
            state.eventSink(MediaViewerEvent.OpenComments)
            navigator.awaitPop()
            navigator.expectNoGoToEvents()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals<List<Pair<ContentRef, VoteDirection>>>(listOf(ContentRef.Post("p1") to VoteDirection.Up), content.votes)
    }

    @Test
    fun postMediaOffersTheCommentsSheet() = runTest {
        val screen = MediaViewerScreen(listOf(MediaItem("https://i.redd.it/a.png", isVideo = false, width = 0, height = 0)), postId = "p1", fromPostMedia = true)
        presenter(screen, FakeResolver { emptyList() }).test {
            assertEquals("p1", awaitItem().commentsPostId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun TestScope.presenter(
        screen: MediaViewerScreen,
        resolver: MediaResolver,
        settings: SettingsRepository = FakeSettings(),
        content: ContentRepository = FakeContent(),
        navigator: FakeNavigator = FakeNavigator(screen),
        dispatcher: TestDispatcher = StandardTestDispatcher(testScheduler),
    ) = MediaViewerPresenter(
        screen = screen,
        navigator = navigator,
        resolver = resolver,
        settings = settings,
        source = content,
        saver = { },
        scopes = PresenterScopes.forTest(OrbitDispatchers.single(dispatcher)),
    )

    private class FakeSettings(initial: AppearanceSettings = AppearanceSettings()) : SettingsRepository {
        override val credentials = MutableStateFlow(ApiCredentials())
        override val appearance = MutableStateFlow(initial)
        override val comments = MutableStateFlow(CommentSettings())
        override val feed = MutableStateFlow(FeedSettings())
        override suspend fun updateCredentials(credentials: ApiCredentials) { this.credentials.value = credentials }
        override suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) { appearance.value = transform(appearance.value) }
        override suspend fun updateComments(transform: (CommentSettings) -> CommentSettings) { comments.value = transform(comments.value) }
        override suspend fun updateFeed(transform: (FeedSettings) -> FeedSettings) { feed.value = transform(feed.value) }
    }

    /** Only what the viewer uses: the linked post and its votes and saves. */
    private class FakeContent : ContentRepository {
        val votes = mutableListOf<Pair<ContentRef, VoteDirection>>()
        override val status = MutableStateFlow(SourceStatus(SourceKind.Reddit, SourceSetup.Ready))
        override val capabilities = MutableStateFlow(SourceCapabilities.All)
        override suspend fun postsByIds(ids: List<String>): List<Post> = ids.map { linkedPost(it) }
        override suspend fun vote(target: ContentRef, direction: VoteDirection) { votes += target to direction }
        override suspend fun setSaved(target: ContentRef, saved: Boolean) = Unit
        override suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post> = unused()
        override suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String?, context: Int): PostWithComments = unused()
        override fun userWebUrl(username: String): String = unused()
        override suspend fun resolveShareLink(url: String): String = unused()
        override suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode> = unused()
        override suspend fun report(target: ContentRef, reason: String) = unused()
        override suspend fun setHidden(target: ContentRef.Post, hidden: Boolean) = unused()
        override suspend fun user(username: String): UserProfile = unused()
        override suspend fun userListing(username: String, section: ProfileSection, sort: ProfileSort, time: TimeRange?, after: String?): Page<ProfileItem> = unused()
        override suspend fun setFollowing(username: String, following: Boolean) = unused()
        override suspend fun setFriend(username: String, friend: Boolean) = unused()
        override suspend fun setBlocked(username: String, blocked: Boolean) = unused()
        override suspend fun friends(): List<Friend> = unused()
        override suspend fun searchCommunities(query: String): List<Subreddit> = unused()
        override suspend fun subscriptions(): List<Subreddit> = unused()
        override suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment = unused()
        override suspend fun editText(target: ContentRef, markdown: String): String = unused()
        override suspend fun delete(target: ContentRef) = unused()
        override suspend fun submitPost(submission: PostSubmission): String = unused()

        private fun linkedPost(id: String) = Post(
            id = id,
            title = "Trip photos",
            author = "someone",
            subreddit = "travel",
            score = 10,
            commentCount = 3,
            createdUtcSeconds = 0,
            permalink = "/r/travel/comments/$id/",
            url = "https://www.reddit.com/r/travel/comments/$id/",
            domain = "self.travel",
            selfText = "Album: https://imgur.com/a/cats",
            isSelf = true,
            isNsfw = false,
            isSpoiler = false,
            isStickied = false,
            flair = null,
            vote = VoteDirection.None,
            isSaved = false,
            thumbnailUrl = null,
            media = Media.None,
        )
    }

    private class FakeResolver(private val answer: () -> List<ResolvedMedia>) : MediaResolver {
        val requests = mutableListOf<HostedMedia>()
        override suspend fun resolve(media: HostedMedia): List<ResolvedMedia> {
            requests += media
            return answer()
        }
    }
}

private fun unused(): Nothing = error("Not used by the viewer tests")
