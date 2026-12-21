package com.jassycliq.orbit.data.update

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readRemaining
import com.jassycliq.orbit.core.permissions.Permission
import com.jassycliq.orbit.core.permissions.PermissionPrompt
import com.jassycliq.orbit.core.permissions.PermissionStatus
import com.jassycliq.orbit.core.permissions.Permissions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.io.readByteArray
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class GitHubAppUpdaterTest {

    private val manifest = """
        {"versionCode": 42, "versionName": "0.1.42", "apkUrl": "https://example.test/orbit.apk",
         "sha256": "abc", "commit": "deadbeef", "notes": "Faster feeds", "extra": true}
    """.trimIndent()

    /** Stands in for the app's DataStore; share one between two updaters to play an app restart. */
    private class MemoryStore : DataStore<Preferences> {
        private val prefs = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = prefs

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(prefs.value).also { prefs.value = it }
    }

    private class FakeApp(private val code: Long?) : InstalledApp {
        /** Each check reads the version first, so this counts checks started. */
        var versionReads = 0
        override val versionCode: Long? get() = code.also { versionReads++ }
        override val versionName: String? = code?.let { "0.1.$it" }
        var installed: ByteArray? = null
        var checksum: String? = null

        override suspend fun install(apk: ByteReadChannel, sha256: String) {
            installed = apk.readRemaining().readByteArray()
            checksum = sha256
        }
    }

    private fun TestScope.client(manifestStatus: HttpStatusCode = HttpStatusCode.OK) = HttpClient(MockEngine) {
        engine {
            addHandler { request ->
                when (request.url.toString()) {
                    GitHubAppUpdater.MANIFEST_URL ->
                        if (manifestStatus == HttpStatusCode.OK) respond(manifest) else respondError(manifestStatus)
                    "https://example.test/orbit.apk" -> respond(byteArrayOf(1, 2, 3))
                    else -> respondError(HttpStatusCode.NotFound)
                }
            }
        }
    }

    /** Answers every request with [answer], counting the requests. */
    private class FakePermissions(private val answer: PermissionStatus = PermissionStatus.Granted) : Permissions {
        var requests = 0
        override fun status(permission: Permission) = answer
        override fun observe(permission: Permission): Flow<PermissionStatus> = flowOf(answer)
        override suspend fun request(permission: Permission) = answer.also { requests++ }
        override val prompt: StateFlow<PermissionPrompt?> = MutableStateFlow(null)
    }

    private fun TestScope.updater(
        app: InstalledApp,
        http: HttpClient = client(),
        store: DataStore<Preferences> = MemoryStore(),
        permissions: Permissions = FakePermissions(),
    ) = GitHubAppUpdater(http, Json { ignoreUnknownKeys = true }, app, permissions, store, backgroundScope)

    @Test
    fun offersNewerBuild() = runTest {
        val updater = updater(FakeApp(code = 41))
        updater.checkOnLaunch()
        val state = assertIs<UpdateState.Available>(updater.state.first { it != UpdateState.Idle })
        assertEquals(AppUpdate(42, "0.1.42", "Faster feeds"), state.update)
    }

    @Test
    fun staysQuietWhenUpToDate() = runTest {
        val updater = updater(FakeApp(code = 42))
        updater.checkOnLaunch()
        advanceUntilIdle()
        assertEquals(UpdateState.Idle, updater.state.value)
    }

    @Test
    fun neverChecksWhenBuildCantSelfUpdate() = runTest {
        val updater = updater(FakeApp(code = null))
        updater.checkOnLaunch()
        advanceUntilIdle()
        assertEquals(UpdateState.Idle, updater.state.value)
    }

    @Test
    fun failedCheckStaysIdle() = runTest {
        val updater = updater(FakeApp(code = 1), client(HttpStatusCode.Forbidden))
        updater.checkOnLaunch()
        advanceUntilIdle()
        assertEquals(UpdateState.Idle, updater.state.value)
    }

    @Test
    fun launchCheckRunsOncePerProcess() = runTest {
        val app = FakeApp(code = 41)
        val updater = updater(app)
        updater.checkOnLaunch()
        updater.state.first { it is UpdateState.Available }
        val reads = app.versionReads
        updater.checkOnLaunch()
        advanceUntilIdle()
        assertEquals(reads, app.versionReads)
    }

    @Test
    fun laterSticksAcrossRestarts() = runTest {
        val store = MemoryStore()
        val first = updater(FakeApp(code = 41), store = store)
        first.checkOnLaunch()
        first.state.first { it is UpdateState.Available }
        first.dismiss()
        advanceUntilIdle()
        assertEquals(UpdateState.Idle, first.state.value)

        val restarted = updater(FakeApp(code = 41), store = store)
        restarted.checkOnLaunch()
        advanceUntilIdle()
        assertEquals(UpdateState.Idle, restarted.state.value)
    }

    @Test
    fun manualCheckOffersBuildPutOffEarlier() = runTest {
        val updater = updater(FakeApp(code = 41))
        updater.checkOnLaunch()
        updater.state.first { it is UpdateState.Available }
        updater.dismiss()
        advanceUntilIdle()
        assertEquals(UpdateCheck.Available, updater.checkNow())
        assertIs<UpdateState.Available>(updater.state.value)
    }

    @Test
    fun manualCheckReportsUpToDateAndFailure() = runTest {
        assertEquals(UpdateCheck.UpToDate, updater(FakeApp(code = 42)).checkNow())
        assertEquals(UpdateCheck.Failed, updater(FakeApp(code = 1), client(HttpStatusCode.Forbidden)).checkNow())
    }

    @Test
    fun installStreamsApkWithChecksum() = runTest {
        val app = FakeApp(code = 41)
        val updater = updater(app)
        updater.checkOnLaunch()
        updater.state.first { it is UpdateState.Available }
        updater.install()
        updater.state.first { it is UpdateState.Idle || it is UpdateState.Failed }
        assertEquals(listOf<Byte>(1, 2, 3), app.installed?.toList())
        assertEquals("abc", app.checksum)
        assertEquals(UpdateState.Idle, updater.state.value)
    }

    @Test
    fun installFailureCanBeRetried() = runTest {
        val app = object : InstalledApp {
            override val versionCode: Long = 41
            override val versionName = "0.1.41"
            override suspend fun install(apk: ByteReadChannel, sha256: String) = throw UpdateChecksumException()
        }
        val updater = updater(app)
        updater.checkOnLaunch()
        updater.state.first { it is UpdateState.Available }
        updater.install()
        updater.state.first { it is UpdateState.Idle || it is UpdateState.Failed }
        assertIs<UpdateState.Failed>(updater.state.value)
    }

    @Test
    fun installWaitsForInstallPermission() = runTest {
        val app = FakeApp(code = 41)
        val permissions = FakePermissions(PermissionStatus.Denied(canAsk = false))
        val updater = updater(app, permissions = permissions)
        updater.checkOnLaunch()
        updater.state.first { it is UpdateState.Available }
        updater.install()
        // The updater works in the app scope (backgroundScope here), which only runCurrent drives.
        runCurrent()
        assertEquals(1, permissions.requests)
        assertEquals(null, app.installed)
        assertIs<UpdateState.Available>(updater.state.value)
    }
}
