package com.jassycliq.orbit.core.mediacache

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import okio.Path.Companion.toPath

@ContributesTo(AppScope::class)
@BindingContainer
object MediaCacheBindings {
    @Provides
    fun directory(): MediaCacheDirectory =
        MediaCacheDirectory(System.getProperty("user.home").toPath() / ".orbit" / "cache")
}
