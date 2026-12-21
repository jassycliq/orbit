package com.jassycliq.orbit.core.mediacache

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import okio.Path.Companion.toOkioPath

@ContributesTo(AppScope::class)
@BindingContainer
object MediaCacheBindings {
    @Provides
    fun directory(context: Application): MediaCacheDirectory = MediaCacheDirectory(context.cacheDir.toOkioPath())
}
