package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.core.model.Accounts
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.source.AccountSession
import com.jassycliq.orbit.data.source.SourceSession
import com.jassycliq.orbit.data.source.active.ActiveAccount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AccountSessionsTest {
    private val world = SourceSession(SourceKind.Lemmy, "lemmy@lemmy.world")
    private val ml = SourceSession(SourceKind.Lemmy, "lemmy@lemmy.ml")
    private val active = MutableStateFlow(world)
    private val accounts = mapOf(world to FakeAccounts(MutableStateFlow(BOTH)), ml to FakeAccounts(MutableStateFlow(BOTH)))
    private val graphs = mutableListOf<FakeAccountGraph>()

    private fun TestScope.sessions() = SourceSessions(
        active,
        { session ->
            FakeSessionGraph(session, backgroundScope, accounts.getValue(session)) { graph ->
                // One account's work must be over before the next account's starts.
                assertTrue(graphs.all { it.closed || it.coroutineScope.coroutineContext.job.isCompleted })
                graphs += graph
            }
        },
        backgroundScope,
    ).also { runCurrent() }

    @Test
    fun switchingAccountsOnOneServerEndsTheOldAccountsWork() = runTest {
        val sessions = sessions()
        val server = sessions.active()
        val jose = sessions.account() as FakeAccountGraph
        val work = jose.coroutineScope.launch { awaitCancellation() }

        accounts.getValue(world).switchAccount("alt")
        val alt = sessions.account() as FakeAccountGraph
        assertEquals(AccountSession(world, "alt"), alt.account)
        assertTrue(jose.closed && work.isCancelled)
        assertFalse(alt.closed)
        // The server's session, which holds every account's token, stays open.
        assertSame(server, sessions.active())
    }

    @Test
    fun accountsOnOneServerKeepTheirOwnHistory() = runTest {
        val sessions = sessions()
        val history = ActiveReadHistoryRepository(sessions)
        history.markRead("a")
        accounts.getValue(world).switchAccount("alt")
        history.markRead("b")
        assertEquals(listOf(listOf("a"), listOf("b")), graphs.map { it.readHistory.readPostIds.value })
    }

    /** The same name on two servers is two accounts, so screens keyed on the session still load again. */
    @Test
    fun theSameNameOnAnotherServerIsAnotherAccount() = runTest {
        val sessions = sessions()
        val current = ActiveAccount(sessions).current
        assertEquals("lemmy@lemmy.world@jose", current.value?.key)
        active.value = ml
        runCurrent()
        assertEquals("lemmy@lemmy.ml@jose", current.value?.key)
        assertEquals("lemmy@lemmy.ml@jose", sessions.account().account.key)
    }

    /** A call made right after picking another account waits for it instead of running as the one being left. */
    @Test
    fun callsDuringASwitchWaitForTheNewAccount() = runTest {
        val sessions = sessions()
        active.value = ml
        val call = async { sessions.account().account }
        assertEquals(AccountSession(ml, "jose"), call.await())
    }

    @Test
    fun signingOutOfTheLastAccountBrowsesSignedOut() = runTest {
        val sessions = sessions()
        accounts.getValue(world).removeAccount("jose")
        assertEquals("alt", sessions.account().account.username)
        accounts.getValue(world).removeAccount("alt")
        assertEquals(AccountSession(world, null), sessions.account().account)
    }

    private companion object {
        val BOTH = Accounts(listOf("jose", "alt"), "jose")
    }
}
