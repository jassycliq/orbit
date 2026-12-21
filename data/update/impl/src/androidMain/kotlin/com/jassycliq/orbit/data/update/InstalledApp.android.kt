package com.jassycliq.orbit.data.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.os.Build
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.data.platform.PlatformContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * Installs updates through a [PackageInstaller] session, so no file or FileProvider is involved: the APK streams
 * straight into the session while its SHA-256 is computed, and the session is only committed when it matches.
 * Android then shows its own install confirmation (and, the first time, the "install unknown apps" toggle).
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AndroidInstalledApp(
    private val app: PlatformContext,
    private val dispatchers: OrbitDispatchers,
) : InstalledApp {

    // Debug builds are signed with a per-machine debug key, so a release APK could never install over them.
    private val selfUpdates = app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0
    private val packageInfo = app.packageManager.getPackageInfo(app.packageName, 0)
    override val versionCode: Long? = packageInfo.longVersionCode.takeIf { selfUpdates }
    override val versionName: String? = packageInfo.versionName.takeIf { selfUpdates }

    private val statusAction = "${app.packageName}.UPDATE_INSTALL_STATUS" // not-ui-text: broadcast action
    private val statusReceiver by lazy {
        InstallStatusReceiver().also { receiver ->
            val filter = IntentFilter(statusAction)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                app.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                app.registerReceiver(receiver, filter)
            }
        }
    }

    override suspend fun install(apk: ByteReadChannel, sha256: String) = withContext(dispatchers.io) {
        statusReceiver
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(app.packageName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            val digest = MessageDigest.getInstance("SHA-256")
            val written = runSuspendCatching {
                session.openWrite("orbit.apk", 0, -1).use { out ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val read = apk.readAvailable(buffer)
                        if (read == -1) break
                        if (read > 0) {
                            digest.update(buffer, 0, read)
                            out.write(buffer, 0, read)
                        }
                    }
                    session.fsync(out)
                }
            }
            val actual = digest.digest().joinToString("") { byte -> "%02x".format(byte) }
            if (written.isFailure || !actual.equals(sha256.trim(), ignoreCase = true)) {
                session.abandon()
                throw written.exceptionOrNull() ?: UpdateChecksumException()
            }
            val status = Intent(statusAction).setPackage(app.packageName)
            // Mutable: the installer adds the status and the confirmation intent as extras.
            val callback = PendingIntent.getBroadcast(app, sessionId, status, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            session.commit(callback.intentSender)
        }
    }

    /** Opens the system's install confirmation when the session asks for the user. */
    private class InstallStatusReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
            if (status != PackageInstaller.STATUS_PENDING_USER_ACTION) return
            val confirm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_INTENT)
            }
            confirm?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}
