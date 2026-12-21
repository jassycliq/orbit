package com.jassycliq.orbit.data.update

import kotlinx.serialization.Serializable

/**
 * `latest.json`, written by the release workflow (.github/workflows/release.yml) next to the APK on each
 * GitHub Release. Fields added later must stay optional so older app builds keep parsing it.
 */
@Serializable
internal data class UpdateManifest(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    /** Lower-case hex SHA-256 of the APK; the installer refuses a download that doesn't match. */
    val sha256: String,
    val commit: String = "",
    val publishedAt: String = "",
    val notes: String = "",
) {
    fun toUpdate() = AppUpdate(versionCode = versionCode, versionName = versionName, notes = notes)
}
