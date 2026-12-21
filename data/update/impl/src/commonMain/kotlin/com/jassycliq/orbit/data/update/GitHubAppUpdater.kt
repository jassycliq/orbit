package com.jassycliq.orbit.data.update

import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Checks the manifest CI publishes with each GitHub Release and installs the APK it points at. The
 * `releases/latest/download/…` URLs always resolve to the newest release's assets.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class GitHubAppUpdater(
    private val httpClient: HttpClient,
    private val json: Json,
    private val installed: InstalledApp,
    @AppCoroutineScope private val scope: CoroutineScope,
) : AppUpdater {

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    override val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var manifest: UpdateManifest? = null
    private var dismissedVersion: Long = 0
    private var job: Job? = null

    override fun check() {
        val current = installed.versionCode ?: return
        if (job?.isActive == true) return
        job = scope.launch {
            // Offline or rate-limited: try again on the next launch rather than bothering the user.
            val latest = runSuspendCatching { fetchManifest() }.getOrNull() ?: return@launch
            if (latest.versionCode <= current || latest.versionCode <= dismissedVersion) return@launch
            manifest = latest
            _state.update { if (it is UpdateState.Downloading) it else UpdateState.Available(latest.toUpdate()) }
        }
    }

    override fun install() {
        val latest = manifest ?: return
        if (job?.isActive == true) return
        val update = latest.toUpdate()
        _state.value = UpdateState.Downloading(update)
        job = scope.launch {
            val result = runSuspendCatching {
                httpClient.prepareGet(latest.apkUrl) {
                    timeout { requestTimeoutMillis = DOWNLOAD_TIMEOUT_MS }
                }.execute { response ->
                    check(response.status.isSuccess()) { "APK download failed: ${response.status}" }
                    installed.install(response.bodyAsChannel(), latest.sha256)
                }
            }
            // On success the system's install prompt takes over; this process ends when the update lands.
            _state.value = if (result.isSuccess) UpdateState.Idle else UpdateState.Failed(update)
        }
    }

    override fun dismiss() {
        manifest?.let { dismissedVersion = it.versionCode }
        _state.value = UpdateState.Idle
    }

    private suspend fun fetchManifest(): UpdateManifest {
        val response = httpClient.get(MANIFEST_URL)
        check(response.status.isSuccess()) { "Update manifest returned ${response.status}" }
        return json.decodeFromString(UpdateManifest.serializer(), response.bodyAsText())
    }

    internal companion object {
        const val MANIFEST_URL = "https://github.com/jassycliq/orbit/releases/latest/download/latest.json"
        private const val DOWNLOAD_TIMEOUT_MS = 10 * 60 * 1000L
    }
}
