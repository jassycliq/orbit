package com.jassycliq.orbit.data.source.cache

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.data.platform.SecretCipher
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.ActiveUserCoroutineScope
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.CachedThread
import com.jassycliq.orbit.data.source.ContentCache
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * One account's cached answers: the last ones in memory, more on [ContentDisk]. [CachingContentRepository] and
 * [CachingInboxRepository] fill it. State is one immutable snapshot, since screens read it on the main thread while
 * loads finish on others.
 */
@SingleIn(ActiveUserScope::class)
@Inject
class AccountContentCache(
    private val account: AccountSession,
    private val disk: ContentDisk,
    private val cipher: SecretCipher,
    private val json: Json,
    private val dispatchers: OrbitDispatchers,
    @ActiveUserCoroutineScope private val scope: CoroutineScope,
) : ContentCache {
    private val state = MutableStateFlow(Snapshot())
    private val writing = Mutex()

    init {
        disk.open(account)
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> peek(key: CacheKey<T>): T? = state.value.entries[key] as T?

    override suspend fun <T : Any> get(key: CacheKey<T>): T? {
        peek(key)?.let { return it }
        val stored = withContext(dispatchers.io) { disk.read(account, key.id)?.let { decode(key, it) } } ?: return null
        // A load that finished meanwhile is newer.
        state.update { if (key in it.entries) it else it.with(key, stored, it.edits) }
        return peek(key)
    }

    override fun post(id: String): Post? {
        val now = state.value
        return now.posts[id] ?: now.entries.entries.firstNotNullOfOrNull { (key, value) -> (value as? PostWithComments)?.post?.takeIf { key is CacheKey.Thread && it.id == id } }
    }

    override fun latestThread(postId: String, sort: CommentSort?, commentId: String?, context: Int): CachedThread? =
        state.value.entries.entries.lastOrNull { (key, _) ->
            key is CacheKey.Thread && key.postId == postId && key.commentId == commentId && key.context == context && (sort == null || key.sort == sort)
        }?.let { (key, value) -> CachedThread((key as CacheKey.Thread).sort, value as PostWithComments) }

    /**
     * Runs [load] and keeps its answer. It goes on in the account's scope when the screen that asked is closed, so
     * switching away before a post has loaded still leaves it ready. What the user did while it ran is applied to the
     * answer, which may have left the server before that.
     */
    internal suspend fun <T : Any> load(key: CacheKey<T>, load: suspend () -> T): T {
        val since = state.value.lastEdit
        return scope.async {
            val loaded = load()
            val now = state.updateAndGet { it.with(key, loaded, it.edits.filter { edit -> edit.number > since || edit.change.lasting }) }
            save(key)
            now.edits.filter { it.number > since && !it.change.lasting }.fold(loaded) { value, edit -> edit.change.applyTo(key, value) }
        }.await()
    }

    /** Posts from a page that isn't kept itself (a later one, or a search), so they can open at once. */
    internal suspend fun loadPosts(load: suspend () -> Page<Post>): Page<Post> {
        val page = load()
        state.update { it.seeing(page.items) }
        return page
    }

    /** Applies [edit] now and undoes it if [send] fails. Sending goes on when the screen that asked is closed. */
    internal suspend fun <T> optimistic(edit: ContentEdit, send: suspend () -> T): T {
        val before = state.value
        val made = apply(edit)
        return scope.async {
            runCatching { send() }.onFailure { undo(made, before) }.getOrThrow()
        }.await()
    }

    internal fun apply(edit: ContentEdit): Long {
        var before = state.value
        val now = state.updateAndGet {
            before = it
            it.with(edit)
        }
        now.entries.forEach { (key, value) -> if (before.entries[key] != value) save(key) }
        return now.lastEdit
    }

    internal fun drop(key: CacheKey<*>) {
        state.update { it.copy(entries = it.entries - key) }
        save(key)
    }

    private fun undo(number: Long, before: Snapshot) {
        val edit = state.value.edits.firstOrNull { it.number == number }?.change ?: return
        val changed = before.entries.filter { (key, value) -> changes(edit, key, value) }
        state.update { now ->
            now.copy(
                entries = LinkedHashMap(now.entries).apply { putAll(changed.filterKeys { it in now.entries }) },
                posts = now.posts.mapValues { (id, post) -> before.posts[id] ?: post },
                edits = now.edits.filter { it.number != number },
            )
        }
        changed.keys.forEach(::save)
    }

    @Suppress("UNCHECKED_CAST")
    private fun changes(edit: ContentEdit, key: CacheKey<*>, value: Any): Boolean = edit.applyTo(key as CacheKey<Any>, value) != value

    /** Writes what [key] holds by the time it's its turn; nothing if it was dropped. */
    private fun save(key: CacheKey<*>) {
        scope.launch(dispatchers.io) {
            writing.withLock {
                @Suppress("UNCHECKED_CAST")
                val value = peek(key as CacheKey<Any>)
                if (value == null) disk.remove(account, key.id) else disk.write(account, key.id, encode(key, value))
            }
        }
    }

    private fun <T : Any> encode(key: CacheKey<T>, value: T): String =
        json.encodeToString(key.serializer(), value).let { if (key.isPrivate) cipher.encrypt(it) else it }

    private fun <T : Any> decode(key: CacheKey<T>, stored: String): T? = try {
        (if (key.isPrivate) cipher.decrypt(stored) else stored)?.let { json.decodeFromString(key.serializer(), it) }
    } catch (_: SerializationException) {
        // Another version of the app wrote it.
        null
    }

    private class Numbered(val number: Long, val change: ContentEdit)

    private data class Snapshot(
        /** Oldest first. */
        val entries: Map<CacheKey<*>, Any> = emptyMap(),
        val posts: Map<String, Post> = emptyMap(),
        val edits: List<Numbered> = emptyList(),
        val lastEdit: Long = 0,
    ) {
        fun <T : Any> with(key: CacheKey<T>, value: T, edits: List<Numbered>): Snapshot {
            val edited = edits.fold(value) { it, edit -> edit.change.applyTo(key, it) }
            val kept = LinkedHashMap(entries)
            kept.remove(key)
            kept[key] = edited
            val threads = key is CacheKey.Thread
            val alike = kept.keys.filter { (it is CacheKey.Thread) == threads }
            alike.take((alike.size - if (threads) MAX_THREADS else MAX_LISTS).coerceAtLeast(0)).forEach(kept::remove)
            return copy(entries = kept).seeing(edited.posts())
        }

        fun with(edit: ContentEdit): Snapshot = copy(
            entries = entries.mapValues { (key, value) ->
                @Suppress("UNCHECKED_CAST")
                edit.applyTo(key as CacheKey<Any>, value)
            },
            posts = posts.mapValues { (_, post) -> edit.applyTo(post) ?: post },
            edits = (edits + Numbered(lastEdit + 1, edit)).takeLast(MAX_EDITS),
            lastEdit = lastEdit + 1,
        )

        fun seeing(seen: List<Post>): Snapshot {
            if (seen.isEmpty()) return this
            val all = LinkedHashMap(posts)
            seen.forEach {
                all.remove(it.id)
                all[it.id] = it
            }
            all.keys.take((all.size - MAX_POSTS).coerceAtLeast(0)).forEach(all::remove)
            return copy(posts = all)
        }
    }

    private companion object {
        const val MAX_THREADS = 30
        const val MAX_LISTS = 20
        const val MAX_POSTS = 1000
        const val MAX_EDITS = 100
    }
}

private fun Any.posts(): List<Post> = when (this) {
    is PostWithComments -> listOf(post)
    is Page<*> -> items.mapNotNull { it as? Post ?: (it as? ProfileItem.PostItem)?.post }
    else -> emptyList()
}

/** Private messages are encrypted on disk, like tokens. */
private val CacheKey<*>.isPrivate: Boolean get() = this is CacheKey.Inbox || this is CacheKey.Conversation

@Suppress("UNCHECKED_CAST")
private fun <T : Any> CacheKey<T>.serializer(): KSerializer<T> = when (this) {
    is CacheKey.Thread -> PostWithComments.serializer()
    is CacheKey.Feed -> Page.serializer(Post.serializer())
    is CacheKey.Profile -> UserProfile.serializer()
    is CacheKey.ProfileList -> Page.serializer(ProfileItem.serializer())
    is CacheKey.Inbox -> Page.serializer(InboxItem.serializer())
    is CacheKey.Conversation -> MessageThread.serializer()
} as KSerializer<T>
