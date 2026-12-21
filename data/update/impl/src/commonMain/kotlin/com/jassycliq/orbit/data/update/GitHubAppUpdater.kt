package com.jassycliq.orbit.data.update

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.permissions.Permission
import com.jassycliq.orbit.core.permissions.Permissions
import com.jassycliq.orbit.core.permissions.isGranted
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Checks the manifest CI publishes with each GitHub Release and installs the APK it points at. The
 * `releases/latest/download/…` URLs always resolve to the newest release's assets. There's no timer or background
 * job: one request when the app starts, and one each time the user taps Settings › Check for updates.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class GitHubAppUpdater(
    private val httpClient: HttpClient,
    private val json: Json,
    private val installed: InstalledApp,
    private val permissions: Permissions,
    /** The app-wide store, where "Later" remembers the build it put off. */
    private val dataStore: DataStore<Preferences>,
    @AppCoroutineScope private val scope: CoroutineScope,
) : AppUpdater {

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    override val state: StateFlow<UpdateState> = _state.asStateFlow()

    override val installedVersion: String? = installed.versionName

    private var manifest: UpdateManifest? = null
    private var checkedOnLaunch = false
    private var job: Job? = null

    override fun checkOnLaunch() {
        if (checkedOnLaunch || installed.versionCode == null) return
        checkedOnLaunch = true
        scope.launch { offerNewer(userAsked = false) }
    }

    override suspend fun checkNow(): UpdateCheck = offerNewer(userAsked = true)

    /** Fetches the manifest and offers its build if it's newer; [userAsked] also offers one the user put off. */
    private suspend fun offerNewer(userAsked: Boolean): UpdateCheck {
        val current = installed.versionCode ?: return UpdateCheck.UpToDate
        // Offline or rate-limited: the launch check stays quiet and tries again next launch.
        val latest = runSuspendCatching { fetchManifest() }.getOrNull() ?: return UpdateCheck.Failed
        if (latest.versionCode <= current) return UpdateCheck.UpToDate
        if (!userAsked && latest.versionCode <= dismissedVersion()) return UpdateCheck.UpToDate
        manifest = latest
        _state.update { if (it is UpdateState.Downloading) it else UpdateState.Available(latest.toUpdate()) }
        return UpdateCheck.Available
    }

    private suspend fun dismissedVersion(): Long = dataStore.data.first()[DISMISSED_VERSION] ?: 0

    override fun install() {
        val latest = manifest ?: return
        if (job?.isActive == true) return
        val update = latest.toUpdate()
        job = scope.launch {
            // Ask for "Install unknown apps" before downloading, not after 30 MB; backing out keeps the offer up.
            if (!permissions.request(Permission.InstallPackages).isGranted) {
                _state.value = UpdateState.Available(update)
                return@launch
            }
            _state.value = UpdateState.Downloading(update)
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
        val putOff = manifest?.versionCode
        _state.value = UpdateState.Idle
        if (putOff != null) scope.launch { dataStore.edit { it[DISMISSED_VERSION] = putOff } }
    }

    private suspend fun fetchManifest(): UpdateManifest {
        val response = httpClient.get(MANIFEST_URL)
        check(response.status.isSuccess()) { "Update manifest returned ${response.status}" }
        return json.decodeFromString(UpdateManifest.serializer(), response.bodyAsText())
    }

    internal companion object {
        const val MANIFEST_URL = "https://github.com/jassycliq/orbit/releases/latest/download/latest.json"
        private val DISMISSED_VERSION = longPreferencesKey("update_dismissed_version") // not-ui-text: DataStore key
        private const val DOWNLOAD_TIMEOUT_MS = 10 * 60 * 1000L
    }
}
