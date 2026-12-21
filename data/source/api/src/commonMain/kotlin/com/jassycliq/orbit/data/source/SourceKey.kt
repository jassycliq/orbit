package com.jassycliq.orbit.data.source

import com.jassycliq.orbit.core.model.SourceKind
import dev.zacsweers.metro.MapKey

/**
 * Keys a source's implementation in the graph's `Map<SourceKind, …>` multibindings. Each source module
 * contributes its repositories with `@ContributesIntoMap` plus this key, and `:data:source:impl` hands features
 * whichever one the user picked, so adding a source never touches the features or the app root.
 */
@MapKey
annotation class SourceKey(val value: SourceKind)
