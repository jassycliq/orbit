package com.jassycliq.orbit.core.designsystem

import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.error_generic
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * What a screen shows for a failed call: the error's own message (data sources write those for people), or
 * [fallback] when it has none. Presenters use it in their scope's `onError`.
 */
suspend fun Throwable.userMessage(fallback: StringResource = Res.string.error_generic): String =
    message?.takeIf { it.isNotBlank() } ?: getString(fallback)
