package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material3.AlertDialog // ds-wrapper
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Orbit's confirmation dialog: a title, an optional [message] or [content], a confirm action and an optional
 * dismiss action. [confirmLoading] shows the confirm action busy while its work runs. [destructive] draws the confirm action in the error color (Delete, Block, Sign out).
 * Tapping outside or pressing back calls [onDismiss], as does the dismiss action.
 */
@Composable
fun OrbitAlertDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    dismissLabel: String? = null,
    confirmEnabled: Boolean = true,
    confirmLoading: Boolean = false,
    dismissEnabled: Boolean = true,
    destructive: Boolean = false,
    content: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(title) },
        // Its own window, like a sheet: nothing in it takes part in shared element flights.
        text = (content ?: message?.let { { Text(it) } })?.let { text -> { NoSharedElements(content = text) } },
        confirmButton = {
            OrbitTextButton(
                onClick = onConfirm,
                enabled = confirmEnabled,
                loading = confirmLoading,
                colors = if (destructive) {
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.textButtonColors()
                },
                content = { Text(confirmLabel) },
            )
        },
        dismissButton = dismissLabel?.let { { OrbitTextButton(onClick = onDismiss, enabled = dismissEnabled, content = { Text(it) }) } },
    )
}
