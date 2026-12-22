package com.jassycliq.orbit.data.source.accounts

import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.mediacache.MediaCacheDirectory
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.cache.ContentDisk
import kotlin.random.Random
import kotlinx.coroutines.test.StandardTestDispatcher
import okio.FileSystem
import com.jassycliq.orbit.core.model.AccountChange
import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.SourceAccount
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.settings.testing.InMemorySettingsRepository
import com.jassycliq.orbit.data.source.session.FakeAccounts
import com.jassycliq.orbit.data.source.session.FakeSessionGraph
import com.jassycliq.orbit.data.source.session.SourceSessions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class SessionAccountDirectoryTest {
    private val disk = ContentDisk(MediaCacheDirectory(FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "orbit-directory-${Random.nextLong()}"))
    private val settings = InMemorySettingsRepository().apply {
        credentials.value = ApiCredentials(source = SourceKind.Lemmy, lemmyInstance = "https://lemmy.world/", piefedInstance = "piefed.social")
    }

    /** Each service's stored accounts, by storage scope: what outlives its session graphs. */
    private val stored = mutableMapOf(
        null to MutableStateFlow(Accounts(listOf("red"), "red")),
        "lemmy@lemmy.world" to MutableStateFlow(Accounts(listOf("lem", "alt"), "lem")),
        "piefed@piefed.social" to MutableStateFlow(Accounts(listOf("pie"), "pie")),
    )
    private val store = MemoryStore()
    private val opened = mutableListOf<String?>()

    private val red = SourceAccount(SourceKind.Reddit, "", "red")
    private val lem = SourceAccount(SourceKind.Lemmy, "lemmy.world", "lem")
    private val alt = lem.copy(username = "alt")
    private val pie = SourceAccount(SourceKind.PieFed, "piefed.social", "pie")

    @Test
    fun theFirstRunCollectsEveryServicesAccounts() = runTest {
        val directory = directory()
        assertEquals(setOf(red, lem, alt, pie), directory.accounts.value.accounts.toSet())
        assertEquals(lem, directory.accounts.value.active)
        assertEquals(directory.accounts.value.accounts, store.saved)
    }

    @Test
    fun switchingToAnotherServiceOpensItOnThatAccount() = runTest {
        val directory = directory()
        directory.apply(AccountChange.SwitchTo(red))
        runCurrent()
        assertEquals(red, directory.accounts.value.active)
        assertEquals(SourceKind.Reddit, settings.credentials.value.source)
        // Back to Lemmy's other account; the instance the user typed stays as it was.
        directory.apply(AccountChange.SwitchTo(alt))
        runCurrent()
        assertEquals(alt, directory.accounts.value.active)
        assertEquals("alt", stored.getValue("lemmy@lemmy.world").value.active)
        assertEquals(4, directory.accounts.value.accounts.size)
    }

    @Test
    fun signingOutOfAnotherServiceLeavesTheAppWhereItIs() = runTest {
        val directory = directory()
        directory.apply(AccountChange.SignOut(pie))
        runCurrent()
        assertEquals(lem, directory.accounts.value.active)
        assertEquals(setOf(red, lem, alt), directory.accounts.value.accounts.toSet())
        assertTrue(stored.getValue("piefed@piefed.social").value.isEmpty)
        assertEquals(SourceKind.Lemmy, settings.credentials.value.source)
    }

    @Test
    fun signingInElsewhereSwitchesOnlyOnceItWorked() = runTest {
        val directory = directory()
        assertTrue(directory.signInWithPassword(SourceKind.Lemmy, "lemmy.ml", "new", "wrong").isFailure)
        runCurrent()
        assertEquals(lem, directory.accounts.value.active)
        assertEquals("https://lemmy.world/", settings.credentials.value.lemmyInstance)

        val added = directory.signInWithPassword(SourceKind.Lemmy, "https://lemmy.ml/", "new", FakeAccounts.PASSWORD).getOrThrow()
        runCurrent()
        assertEquals(SourceAccount(SourceKind.Lemmy, "lemmy.ml", "new"), added)
        assertEquals(added, directory.accounts.value.active)
        // The other instance's accounts are still listed.
        assertTrue(lem in directory.accounts.value.accounts)
    }

    @Test
    fun addingASecondAccountKeepsTheFirst() = runTest {
        val directory = directory()
        for (name in listOf("second", "third")) {
            val added = directory.signInWithPassword(SourceKind.PieFed, "piefed.social", name, FakeAccounts.PASSWORD).getOrThrow()
            assertEquals(added, directory.accounts.value.active)
        }
        assertEquals(listOf("pie", "second", "third"), directory.accounts.value.accountsOn(SourceKind.PieFed, "piefed.social").map { it.username })
        directory.apply(AccountChange.SwitchTo(pie))
        runCurrent()
        assertEquals(pie, directory.accounts.value.active)
    }

    @Test
    fun signingInOnAWebsiteStaysPutUntilItWorked() = runTest {
        val directory = directory()
        val request = directory.beginWebsiteSignIn(SourceKind.Reddit)
        runCurrent()
        assertEquals(lem, directory.accounts.value.active)
        assertTrue(directory.completeWebsiteSignIn(SourceKind.Reddit, request, "orbit://?error=access_denied").isFailure)
        runCurrent()
        assertEquals(lem, directory.accounts.value.active)

        val added = directory.completeWebsiteSignIn(SourceKind.Reddit, request, "orbit://?code=blue").getOrThrow()
        runCurrent()
        assertEquals(added, directory.accounts.value.active)
        assertEquals(listOf("red", "blue"), directory.accounts.value.accountsOn(SourceKind.Reddit, "").map { it.username })
    }

    @Test
    fun aStoredListIsUsedWithoutOpeningEveryService() = runTest {
        store.saved = listOf(pie, lem, alt)
        val directory = directory()
        assertEquals(listOf(pie, lem, alt), directory.accounts.value.accounts)
        assertEquals(listOf<String?>("lemmy@lemmy.world"), opened)
        directory.apply(AccountChange.Move(0, 2))
        assertEquals(listOf(lem, alt, pie), store.saved)
    }

    @Test
    fun signingOutDeletesWhatTheAccountCached() = runTest {
        val directory = directory()
        val session = SourceSession.of(ApiCredentials(source = SourceKind.PieFed).withInstance(SourceKind.PieFed, "piefed.social"))
        disk.write(AccountSession(session, "pie"), "feed", "posts")
        disk.write(AccountSession(session, null), "feed", "posts")
        directory.apply(AccountChange.SignOut(pie))
        runCurrent()
        assertEquals(null, disk.read(AccountSession(session, "pie"), "feed"))
        assertEquals("posts", disk.read(AccountSession(session, null), "feed"))
    }

    private fun TestScope.directory(): SessionAccountDirectory {
        val sessions = SourceSessions(
            settings,
            { session ->
                opened += session.storageScope
                FakeSessionGraph(session, backgroundScope, FakeAccounts(stored.getOrPut(session.storageScope) { MutableStateFlow(Accounts()) }))
            },
            backgroundScope,
        )
        return SessionAccountDirectory(sessions, settings, store, disk, OrbitDispatchers.single(StandardTestDispatcher(testScheduler)), backgroundScope).also { runCurrent() }
    }

    private class MemoryStore : AccountListStore {
        var saved: List<SourceAccount>? = null
        override suspend fun load() = saved
        override suspend fun save(accounts: List<SourceAccount>) {
            saved = accounts
        }
    }
}
