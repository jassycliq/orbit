package com.jassycliq.orbit.data.update

import io.ktor.utils.io.ByteReadChannel

/** The running app as far as self-updating goes; Android installs, desktop never offers. */
internal interface InstalledApp {
    /** Version code of this build, or null when it can't self-update (desktop, debug builds). */
    val versionCode: Long?

    /** Version name of this build ("0.1.42"), or null when it can't self-update. */
    val versionName: String?

    /**
     * Streams [apk] into the system installer, checks it against [sha256] and hands it over; the system then
     * asks the user to confirm. Throws when the download breaks off or the checksum doesn't match.
     */
    suspend fun install(apk: ByteReadChannel, sha256: String)
}

internal class UpdateChecksumException : IllegalStateException("Downloaded update doesn't match its checksum")
