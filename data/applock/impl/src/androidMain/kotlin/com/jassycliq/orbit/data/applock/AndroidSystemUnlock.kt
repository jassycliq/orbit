package com.jassycliq.orbit.data.applock

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import com.jassycliq.orbit.data.platform.PlatformContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * The system BiometricPrompt with the screen lock as the fallback (fingerprint or face, else the PIN, pattern or
 * password), so Orbit never sees or stores a passcode. Android 9 has no prompt that offers the screen lock, so
 * the lock is unsupported there.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class AndroidSystemUnlock(
    private val app: PlatformContext,
    private val activities: ActivityTracker,
) : SystemUnlock {

    override fun availability(): LockAvailability = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
            // A system that refuses the question (e.g. a missing permission) means no lock, never a crash.
            val manager = app.getSystemService(BiometricManager::class.java)
            val answer = runCatching { manager?.canAuthenticate(AUTHENTICATORS) }.getOrNull()
            when (answer) {
                BiometricManager.BIOMETRIC_SUCCESS -> LockAvailability.Available
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> LockAvailability.NotSetUp
                else -> LockAvailability.Unsupported
            }
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
            if (app.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true) LockAvailability.Available else LockAvailability.NotSetUp
        else -> LockAvailability.Unsupported
    }

    override suspend fun authenticate(prompt: UnlockPrompt): UnlockResult = suspendCancellableCoroutine { continuation ->
        val context: Context = activities.current ?: app
        val builder = BiometricPrompt.Builder(context).setTitle(prompt.title)
        prompt.subtitle?.let(builder::setSubtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(AUTHENTICATORS)
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        val cancel = CancellationSignal()
        continuation.invokeOnCancellation { cancel.cancel() }
        builder.build().authenticate(
            cancel,
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    if (continuation.isActive) continuation.resume(UnlockResult.Unlocked)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val result = when (errorCode) {
                        BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED, BiometricPrompt.BIOMETRIC_ERROR_CANCELED -> UnlockResult.Cancelled
                        else -> UnlockResult.Failed
                    }
                    if (continuation.isActive) continuation.resume(result)
                }
                // onAuthenticationFailed is one wrong finger; the prompt stays up for another try.
            },
        )
    }

    private companion object {
        /** Any enrolled biometric, or the screen lock: whatever the user unlocks their phone with. */
        const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }
}
