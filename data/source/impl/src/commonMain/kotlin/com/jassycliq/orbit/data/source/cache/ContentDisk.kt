package com.jassycliq.orbit.data.source.cache

import com.jassycliq.orbit.core.mediacache.MediaCacheDirectory
import com.jassycliq.orbit.core.mediacache.MediaStore
import com.jassycliq.orbit.data.source.AccountSession
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM

/**
 * Cached answers on disk: a folder per account in the app's cache folder, a file per answer. The oldest go once all
 * accounts together pass [MAX_BYTES]. It's only a cache, so a file that can't be read or written counts as missing.
 * Every call blocks on disk: callers use the IO dispatcher.
 */
@SingleIn(AppScope::class)
@Inject
class ContentDisk(directory: MediaCacheDirectory) : MediaStore {
    private val files = FileSystem.SYSTEM

    // The number goes up when what's stored changes shape, and older folders are dropped.
    private val root: Path = directory.path / "content"
    private val current: Path = root / "v1"
    private val lock = Mutex()
    private val signedOut = MutableStateFlow(emptySet<String>())
    private var writtenSinceTrim = Long.MAX_VALUE / 2

    /** The account is in use (again), so what it loads is kept. */
    fun open(account: AccountSession): Unit = signedOut.update { it - account.key }

    suspend fun read(account: AccountSession, id: String): String? = lock.withLock {
        attempt { file(account, id).takeIf(files::exists)?.let { path -> files.read(path) { readUtf8() } } }
    }

    suspend fun write(account: AccountSession, id: String, content: String): Unit = lock.withLock {
        // A load that was still running when the account was signed out.
        if (account.key in signedOut.value) return
        attempt {
            val path = file(account, id)
            files.createDirectories(path.parent!!)
            // Never a half-written file under the real name, whenever the app is killed.
            val temporary = path.parent!! / (path.name + ".tmp")
            files.write(temporary) { writeUtf8(content) }
            files.atomicMove(temporary, path)
            writtenSinceTrim += content.length
            if (writtenSinceTrim > TRIM_EVERY_BYTES) trim()
        }
    }

    suspend fun remove(account: AccountSession, id: String): Unit = lock.withLock {
        attempt { files.delete(file(account, id), mustExist = false) }
    }

    /** Deletes everything [account] cached, and keeps anything it's still loading from coming back. */
    suspend fun signOut(account: AccountSession): Unit = lock.withLock {
        signedOut.update { it + account.key }
        attempt { files.deleteRecursively(folder(account), mustExist = false) }
    }

    override fun usedBytes(): Long = attempt { stored().sumOf { it.bytes } } ?: 0

    override fun clear() {
        attempt { files.deleteRecursively(root, mustExist = false) }
    }

    private fun trim() {
        writtenSinceTrim = 0
        files.listOrNull(root).orEmpty().filter { it != current }.forEach { files.deleteRecursively(it) }
        var bytes = 0L
        stored().sortedByDescending { it.written }.forEach {
            bytes += it.bytes
            if (bytes > MAX_BYTES) files.delete(it.path, mustExist = false)
        }
    }

    private class Stored(val path: Path, val bytes: Long, val written: Long)

    private fun stored(): List<Stored> = files.listOrNull(current).orEmpty().flatMap { files.listOrNull(it).orEmpty() }.mapNotNull { path ->
        files.metadataOrNull(path)?.let { Stored(path, it.size ?: 0, it.lastModifiedAtMillis ?: 0) }
    }

    // Hashed: names can hold anything, and the folder shouldn't list what was read.
    private fun folder(account: AccountSession): Path = current / account.key.hashed()

    private fun file(account: AccountSession, id: String): Path = folder(account) / id.hashed()

    private fun String.hashed(): String = encodeUtf8().sha256().hex()

    private inline fun <T> attempt(block: () -> T): T? = try {
        block()
    } catch (_: IOException) {
        null
    }

    internal companion object {
        const val MAX_BYTES = 50L * 1024 * 1024
        private const val TRIM_EVERY_BYTES = 5L * 1024 * 1024
    }
}

/** Counts it in Settings' cache size, and empties it with Clear media cache. */
@ContributesTo(AppScope::class)
@BindingContainer
interface ContentDiskBinding {
    @Binds
    @IntoSet
    val ContentDisk.store: MediaStore
}
