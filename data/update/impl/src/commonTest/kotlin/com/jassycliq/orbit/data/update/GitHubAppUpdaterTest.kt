package com.jassycliq.orbit.data.update

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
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

    private class FakeApp(override val versionCode: Long?) : InstalledApp {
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

    private fun TestScope.updater(app: InstalledApp, http: HttpClient = client()) =
        GitHubAppUpdater(http, Json { ignoreUnknownKeys = true }, app, backgroundScope)

    @Test
    fun offersNewerBuild() = runTest {
        val updater = updater(FakeApp(versionCode = 41))
        updater.check()
        val state = assertIs<UpdateState.Available>(updater.state.first { it != UpdateState.Idle })
        assertEquals(AppUpdate(42, "0.1.42", "Faster feeds"), state.update)
    }

    @Test
    fun staysQuietWhenUpToDate() = runTest {
        val updater = updater(FakeApp(versionCode = 42))
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.Idle, updater.state.value)
    }

    @Test
    fun neverChecksWhenBuildCantSelfUpdate() = runTest {
        val updater = updater(FakeApp(versionCode = null))
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.Idle, updater.state.value)
    }

    @Test
    fun failedCheckStaysIdle() = runTest {
        val updater = updater(FakeApp(versionCode = 1), client(HttpStatusCode.Forbidden))
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.Idle, updater.state.value)
    }

    @Test
    fun dismissHidesThatVersion() = runTest {
        val updater = updater(FakeApp(versionCode = 41))
        updater.check()
        updater.state.first { it is UpdateState.Available }
        updater.dismiss()
        updater.check()
        advanceUntilIdle()
        assertEquals(UpdateState.Idle, updater.state.value)
    }

    @Test
    fun installStreamsApkWithChecksum() = runTest {
        val app = FakeApp(versionCode = 41)
        val updater = updater(app)
        updater.check()
        updater.state.first { it is UpdateState.Available }
        updater.install()
        updater.state.first { it !is UpdateState.Downloading }
        assertEquals(listOf<Byte>(1, 2, 3), app.installed?.toList())
        assertEquals("abc", app.checksum)
        assertEquals(UpdateState.Idle, updater.state.value)
    }

    @Test
    fun installFailureCanBeRetried() = runTest {
        val app = object : InstalledApp {
            override val versionCode: Long = 41
            override suspend fun install(apk: ByteReadChannel, sha256: String) = throw UpdateChecksumException()
        }
        val updater = updater(app)
        updater.check()
        updater.state.first { it is UpdateState.Available }
        updater.install()
        updater.state.first { it !is UpdateState.Downloading }
        assertIs<UpdateState.Failed>(updater.state.value)
    }
}
