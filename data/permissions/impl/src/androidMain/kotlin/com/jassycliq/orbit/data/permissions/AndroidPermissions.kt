package com.jassycliq.orbit.data.permissions

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import com.jassycliq.orbit.core.coroutines.OrbitDispatchers
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.permissions.Permission
import com.jassycliq.orbit.core.permissions.PermissionPrompt
import com.jassycliq.orbit.core.permissions.PermissionStatus
import com.jassycliq.orbit.core.permissions.Permissions
import com.jassycliq.orbit.core.permissions.PromptKind
import com.jassycliq.orbit.core.permissions.UnavailableReason
import com.jassycliq.orbit.data.platform.ActivityTracker
import com.jassycliq.orbit.data.platform.PlatformContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/**
 * The only place Orbit calls Android's permission APIs. Statuses are read fresh each time (the user can change
 * them in Settings at any point) and any platform failure reads as Unavailable instead of throwing. Requests run
 * one at a time on the resumed activity's ActivityResultRegistry, so any coroutine can await one; Orbit's own
 * rationale and "open settings" prompts go through [PromptHost] to the app's PermissionPrompts.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AndroidPermissions(
    private val app: PlatformContext,
    private val activities: ActivityTracker,
    private val dispatchers: OrbitDispatchers,
) : Permissions {

    private val host = PromptHost()
    private val requests = Mutex()
    private val answered = MutableStateFlow(0)
    private val keys = AtomicInteger()

    /** Runtime permissions the system won't ask for again (denied with "don't ask again", or twice). */
    private val deniedForGood by lazy { app.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    /** The manifest's `<uses-permission>` names, as installed. */
    private val declared: Set<String> by lazy {
        runCatching {
            val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            info.requestedPermissions.orEmpty().toSet()
        }.getOrDefault(emptySet())
    }

    override val prompt: StateFlow<PermissionPrompt?> = host.prompt

    override fun status(permission: Permission): PermissionStatus =
        runCatching { read(permission) }.getOrElse { PermissionStatus.Unavailable(UnavailableReason.Unsupported) }

    override fun observe(permission: Permission): Flow<PermissionStatus> =
        combine(activities.resumes, answered) { _, _ -> status(permission) }.distinctUntilChanged()

    override suspend fun request(permission: Permission): PermissionStatus = requests.withLock {
        val now = status(permission)
        if (now !is PermissionStatus.Denied) return@withLock now
        runSuspendCatching { withContext(dispatchers.main) { ask(permission, now) } }
        answered.value++
        status(permission)
    }

    private fun read(permission: Permission): PermissionStatus = when (permission) {
        Permission.Biometric -> declaredOr(permission) { biometric() }
        Permission.InstallPackages -> declaredOr(permission) {
            if (app.packageManager.canRequestPackageInstalls()) PermissionStatus.Granted else PermissionStatus.Denied(canAsk = false)
        }
        // Android 10+ writes to the gallery through MediaStore without any permission (and drops the declaration,
        // which carries maxSdkVersion 28), so only Android 9 checks.
        Permission.SaveToGallery ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) PermissionStatus.Granted else declaredOr(permission) { runtime(permission) }
        Permission.Notifications -> when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> declaredOr(permission) { runtime(permission) }
            app.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true -> PermissionStatus.Granted
            else -> PermissionStatus.Denied(canAsk = false)
        }
    }

    /** NotDeclared, instead of the SecurityException the platform would throw, when the manifest misses it. */
    private inline fun declaredOr(permission: Permission, status: () -> PermissionStatus): PermissionStatus =
        if (permission.manifestName in declared) status() else PermissionStatus.Unavailable(UnavailableReason.NotDeclared)

    private fun biometric(): PermissionStatus = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
            when (app.getSystemService(BiometricManager::class.java)?.canAuthenticate(AUTHENTICATORS)) {
                BiometricManager.BIOMETRIC_SUCCESS -> PermissionStatus.Granted
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> PermissionStatus.Unavailable(UnavailableReason.NotSetUp)
                else -> PermissionStatus.Unavailable(UnavailableReason.Unsupported)
            }
        // Android 10's prompt can fall back to the screen lock, so any secure lock screen will do.
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
            if (app.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true) {
                PermissionStatus.Granted
            } else {
                PermissionStatus.Unavailable(UnavailableReason.NotSetUp)
            }
        // Android 9 has no prompt that offers the screen lock.
        else -> PermissionStatus.Unavailable(UnavailableReason.Unsupported)
    }

    private fun runtime(permission: Permission): PermissionStatus {
        val name = permission.manifestName
        return if (app.checkSelfPermission(name) == PackageManager.PERMISSION_GRANTED) {
            if (deniedForGood.contains(name)) deniedForGood.edit().remove(name).apply()
            PermissionStatus.Granted
        } else {
            PermissionStatus.Denied(canAsk = !deniedForGood.getBoolean(name, false))
        }
    }

    /** Walks the user through granting [permission]; runs on the main thread. */
    private suspend fun ask(permission: Permission, now: PermissionStatus.Denied) {
        activities.current as? ComponentActivity ?: return
        when {
            permission == Permission.InstallPackages -> {
                if (!host.ask(permission, PromptKind.OpenSettings)) return
                openSettings(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri()))
            }
            !now.canAsk || !permission.isRuntime() -> {
                if (!host.ask(permission, PromptKind.OpenSettings)) return
                openSettings(settingsPage(permission))
            }
            else -> {
                val name = permission.manifestName
                val before = activities.current as? ComponentActivity ?: return
                if (before.shouldShowRequestPermissionRationale(name) && !host.ask(permission, PromptKind.Rationale)) return
                val activity = activities.current as? ComponentActivity ?: return
                val granted = activity.awaitResult(ActivityResultContracts.RequestPermission(), name)
                // Denied and no rationale to show any more: the system won't show its dialog again.
                if (!granted && !activity.shouldShowRequestPermissionRationale(name)) {
                    deniedForGood.edit().putBoolean(name, true).apply()
                }
            }
        }
    }

    private fun Permission.isRuntime(): Boolean = when (this) {
        Permission.SaveToGallery -> true
        Permission.Notifications -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        Permission.Biometric, Permission.InstallPackages -> false
    }

    private fun settingsPage(permission: Permission): Intent = when (permission) {
        Permission.Notifications ->
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)
        else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri())
    }

    private fun packageUri(): Uri = Uri.fromParts("package", app.packageName, null) // not-ui-text: URI scheme

    /** Opens a settings page and returns when the user comes back from it. */
    private suspend fun openSettings(intent: Intent) {
        val activity = activities.current as? ComponentActivity ?: return
        activity.awaitResult(ActivityResultContracts.StartActivityForResult(), intent)
    }

    private suspend fun <I, O> ComponentActivity.awaitResult(contract: ActivityResultContract<I, O>, input: I): O =
        suspendCancellableCoroutine { continuation ->
            var launcher: ActivityResultLauncher<I>? = null
            launcher = activityResultRegistry.register("orbit-permission-${keys.incrementAndGet()}", contract) { result ->
                launcher?.unregister()
                if (continuation.isActive) continuation.resume(result)
            }
            continuation.invokeOnCancellation { runOnUiThread { launcher?.unregister() } }
            launcher.launch(input)
        }

    private companion object {
        const val PREFS = "orbit_permissions" // not-ui-text: SharedPreferences file

        /** The app lock's prompt accepts any enrolled biometric or the screen lock (see AndroidSystemUnlock). */
        const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }
}
