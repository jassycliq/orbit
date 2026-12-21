package com.jassycliq.orbit.core.permissions

/** Where a [Permission] stands right now. Checks never throw; a platform failure reads as [Unavailable]. */
sealed interface PermissionStatus {
    /** Usable now. */
    data object Granted : PermissionStatus

    /**
     * The user hasn't allowed it. With [canAsk] a request shows the system dialog; without it the system won't
     * ask again (denied twice, or special access), so a request offers the app's system settings page instead.
     */
    data class Denied(val canAsk: Boolean) : PermissionStatus

    /** Can't be granted here, whatever the user does in Orbit. */
    data class Unavailable(val reason: UnavailableReason) : PermissionStatus
}

enum class UnavailableReason {
    /** The device could do it once set up (no fingerprint enrolled, no screen lock). */
    NotSetUp,

    /** This device, OS version or platform can't (no biometric hardware, desktop, ...). */
    Unsupported,

    /** The APK doesn't declare the manifest permission: a build mistake, reported instead of crashing. */
    NotDeclared,
}

val PermissionStatus.isGranted: Boolean get() = this == PermissionStatus.Granted
