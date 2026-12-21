package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_try_again
import com.jassycliq.orbit.core.designsystem.resources.missing_instance_message
import com.jassycliq.orbit.core.designsystem.resources.missing_instance_title
import com.jassycliq.orbit.core.designsystem.resources.missing_key_action
import com.jassycliq.orbit.core.designsystem.resources.missing_key_message
import com.jassycliq.orbit.core.designsystem.resources.missing_key_title
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.SourceRequirement
import org.jetbrains.compose.resources.stringResource

/** Full-area expressive loading indicator (the M3E morphing shape). */
@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LoadingIndicator(Modifier.size(Dimens.loadingIndicator))
    }
}

/** Full-area error: say what happened and what to do, with a retry when one makes sense. */
@Composable
fun ErrorState(message: String, onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(Dimens.space32),
        verticalArrangement = Arrangement.spacedBy(Dimens.space16, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (onRetry != null) Button(onClick = onRetry) { Text(stringResource(Res.string.action_try_again)) }
    }
}

/**
 * Full-area empty state: [title] says what would be here, [message] how to get it here, and the optional
 * action does that. The title is the screen's one emphasized text.
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxSize().padding(Dimens.space32),
        verticalArrangement = Arrangement.spacedBy(Dimens.space8, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleLargeEmphasized, textAlign = TextAlign.Center)
        if (message != null) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            FilledTonalButton(onClick = onAction, modifier = Modifier.padding(top = Dimens.space8)) { Text(actionLabel) }
        }
    }
}

/**
 * Full-area state for a data source that can't be used until the user sets it up (an
 * `ApiKeyMissingException` from any source): names [serviceName], says what's missing ([requirement]: a key,
 * or which server to use) and opens Settings › API keys.
 */
@Composable
fun MissingApiKeyState(
    serviceName: String,
    onOpenApiKeys: () -> Unit,
    modifier: Modifier = Modifier,
    requirement: SourceRequirement = SourceRequirement.ClientId,
) {
    val (title, message) = when (requirement) {
        SourceRequirement.ClientId -> Res.string.missing_key_title to Res.string.missing_key_message
        SourceRequirement.InstanceUrl -> Res.string.missing_instance_title to Res.string.missing_instance_message
    }
    EmptyState(
        title = stringResource(title, serviceName),
        message = stringResource(message, serviceName),
        actionLabel = stringResource(Res.string.missing_key_action),
        onAction = onOpenApiKeys,
        modifier = modifier,
    )
}
