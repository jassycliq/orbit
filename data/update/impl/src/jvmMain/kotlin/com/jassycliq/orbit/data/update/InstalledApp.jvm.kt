package com.jassycliq.orbit.data.update

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import io.ktor.utils.io.ByteReadChannel

/** Desktop runs from Gradle or a local build, so it never offers updates. */
@ContributesBinding(AppScope::class)
internal class DesktopInstalledApp : InstalledApp {
    override val versionCode: Long? = null
    override val versionName: String? = null

    override suspend fun install(apk: ByteReadChannel, sha256: String) = Unit
}
