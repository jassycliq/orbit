package com.jassycliq.orbit.data.source.cache

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.childScope
import com.jassycliq.orbit.core.mediacache.MediaCacheDirectory
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.testing.InMemoryContentRepository
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.SYSTEM

class AccountContentCacheTest {
    private val folder = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "orbit-content-${Random.nextLong()}"
    private val disk = ContentDisk(MediaCacheDirectory(folder))
    private val source = InMemoryContentRepository().apply { thread = { id, _ -> thread(id) } }
    private val account = AccountSession(SourceSession(SourceKind.Lemmy, "lemmy@lemmy.world", "https://lemmy.world"), "jose")
    private val key = CacheKey.Thread("p", CommentSort.Top)

    @AfterTest
    fun cleanUp() = FileSystem.SYSTEM.deleteRecursively(folder, mustExist = false)

    @Test
    fun aLoadedThreadIsThereAtOnceAndAfterARestart() = runTest {
        val cache = cache()
        repository(cache).postWithComments("p", CommentSort.Top)
        assertEquals(thread("p"), cache.peek(key))
        runCurrent()

        val restarted = cache()
        assertNull(restarted.peek(key))
        assertEquals(thread("p"), restarted.get(key))
        assertEquals(CommentSort.Top, restarted.latestThread("p", sort = null, commentId = null, context = 0)?.sort)
    }

    @Test
    fun everyKindOfMediaSurvivesTheDisk() = runTest {
        val media = listOf(
            Media.None,
            Media.Image("u", 1, 2, "p", animated = true),
            Media.Gallery(listOf(Media.Image("u", 1, 2)), listOf("caption", null)),
            Media.Video("u", "h", 1, 2, "p", isGif = false),
            Media.Link("u", null),
        )
        source.posts = media.mapIndexed { i, it -> post("$i").copy(media = it) }
        repository(cache()).feed("pics", FeedSort.Hot, null, after = null)
        runCurrent()
        assertEquals(media, cache().get(CacheKey.Feed("pics", FeedSort.Hot, null))?.items?.map { it.media })
    }

    @Test
    fun aPostSeenInAnyPageOfAFeedCanOpenAtOnce() = runTest {
        source.feedPage = { _, after -> if (after == null) Page(listOf(post("first")), "2") else Page(listOf(post("later")), null) }
        val cache = cache()
        val repository = repository(cache)
        repository.feed(null, FeedSort.Hot, null, after = null)
        repository.feed(null, FeedSort.Hot, null, after = "2")
        assertNotNull(cache.post("first"))
        assertNotNull(cache.post("later"))
    }

    @Test
    fun aVoteShowsEverywhereAndGoesBackWhenItFails() = runTest {
        source.posts = listOf(post("p"))
        val cache = cache()
        val repository = repository(cache)
        repository.feed(null, FeedSort.Hot, null, after = null)
        repository.postWithComments("p", CommentSort.Top)

        repository.vote(ContentRef.Post("p"), VoteDirection.Up)
        assertEquals(VoteDirection.Up, cache.peek(key)?.post?.vote)
        assertEquals(11, cache.peek(CacheKey.Feed(null, FeedSort.Hot, null))?.items?.single()?.score)

        source.writeFailure = IllegalStateException("offline")
        assertFailsWith<IllegalStateException> { repository.vote(ContentRef.Post("p"), VoteDirection.Down) }
        assertEquals(VoteDirection.Up, cache.peek(key)?.post?.vote)
        assertEquals(11, cache.post("p")?.score)
    }

    /** Opening refreshes, so a vote right after opening meets an answer that left the server before it. */
    @Test
    fun aVoteMadeWhileTheThreadLoadsIsntLost() = runTest {
        val answer = CompletableDeferred<Unit>()
        source.thread = { id, _ -> thread(id).also { answer.await() } }
        val cache = cache()
        val repository = repository(cache)
        var loaded: PostWithComments? = null
        backgroundScope.launch { loaded = repository.postWithComments("p", CommentSort.Top) }
        runCurrent()
        repository.vote(ContentRef.Comment("c"), VoteDirection.Up)
        answer.complete(Unit)
        runCurrent()
        assertEquals(VoteDirection.Up, (loaded?.comments?.single() as CommentNode.Comment).vote)
        assertEquals(loaded, cache.peek(key))
    }

    @Test
    fun switchingAwayBeforeAPostLoadsStillKeepsIt() = runTest {
        val answer = CompletableDeferred<Unit>()
        source.thread = { id, _ -> thread(id).also { answer.await() } }
        val cache = cache()
        val screen = backgroundScope.launch { repository(cache).postWithComments("p", CommentSort.Top) }
        runCurrent()
        screen.cancel()
        answer.complete(Unit)
        runCurrent()
        assertNotNull(cache.peek(key))
    }

    @Test
    fun accountsNeverSeeEachOthers() = runTest {
        repository(cache()).postWithComments("p", CommentSort.Top)
        runCurrent()
        assertNull(cache(account.copy(username = "other")).get(key))
    }

    @Test
    fun privateMessagesAreEncryptedOnDisk() = runTest {
        val item = InboxItem("m", InboxItem.Kind.Message, "someone", null, "s", "a secret", null, null, 0, true, 0, VoteDirection.None, null, "m")
        cache().load(CacheKey.Inbox(InboxBox.All)) { Page(listOf(item), null) }
        runCurrent()
        assertTrue(assertNotNull(disk.read(account, CacheKey.Inbox(InboxBox.All).id)).startsWith("locked:"))
        assertEquals(item, cache().get(CacheKey.Inbox(InboxBox.All))?.items?.single())
    }

    @Test
    fun aFileFromAnotherVersionCountsAsMissing() = runTest {
        disk.write(account, key.id, """{"something":"else"}""")
        assertNull(cache().get(key))
    }

    @Test
    fun theDiskStaysUnderItsLimit() = runTest {
        val megabyte = "x".repeat(1024 * 1024)
        repeat(60) { disk.write(account, "$it", megabyte) }
        assertTrue(disk.usedBytes() <= ContentDisk.MAX_BYTES + 6 * 1024 * 1024)
        assertNotNull(disk.read(account, "59"))
    }

    @Test
    fun aLoadThatEndsAfterSigningOutLeavesNothingBehind() = runTest {
        val cache = cache()
        disk.signOut(account)
        repository(cache).postWithComments("p", CommentSort.Top)
        runCurrent()
        assertNull(disk.read(account, key.id))
    }

    private fun repository(cache: AccountContentCache): ContentRepository = CachingContentRepository(source, cache)

    private fun TestScope.cache(of: AccountSession = account) =
        AccountContentCache(of, disk, ReversingCipher, Json, OrbitDispatchers.single(StandardTestDispatcher(testScheduler)), backgroundScope.childScope())

    private object ReversingCipher : SecretCipher {
        override fun encrypt(plaintext: String) = "locked:" + plaintext.reversed()
        override fun decrypt(stored: String) = stored.removePrefix("locked:").reversed()
    }

    private fun thread(id: String) = PostWithComments(
        post(id),
        listOf(CommentNode.Comment("c", 0, "a", "body", 1, 0, false, false, VoteDirection.None, false, null, emptyList())),
    )

    private fun post(id: String) = Post(
        id = id, title = id, author = "a", subreddit = "pics", score = 10, commentCount = 1, createdUtcSeconds = 0, permalink = "", url = "",
        domain = "", selfText = "", isSelf = true, isNsfw = false, isSpoiler = false, isStickied = false, flair = null,
        vote = VoteDirection.None, isSaved = false, thumbnailUrl = null, media = Media.None,
    )
}
