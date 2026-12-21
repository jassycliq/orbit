package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.runtime.Composable

/**
 * Returns a function that shares plain text (usually a link): the system share sheet on Android, the
 * clipboard on desktop. The function returns true when the text was copied rather than shared, so callers
 * can confirm with a "Link copied" toast.
 */
@Composable
expect fun rememberShareText(): (String) -> Boolean
