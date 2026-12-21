package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.designsystem.components.OrbitCard
import com.jassycliq.orbit.core.designsystem.components.OrbitCardTone
import com.jassycliq.orbit.core.designsystem.components.OrbitChoiceGroup
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.ApiCredentials
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.api_keys_client_id
import com.jassycliq.orbit.feature.settings.resources.api_keys_imgur
import com.jassycliq.orbit.feature.settings.resources.api_keys_imgur_help
import com.jassycliq.orbit.feature.settings.resources.api_keys_lemmy_help
import com.jassycliq.orbit.feature.settings.resources.api_keys_lemmy_instance
import com.jassycliq.orbit.feature.settings.resources.api_keys_lemmy_instance_example
import com.jassycliq.orbit.feature.settings.resources.api_keys_piefed_help
import com.jassycliq.orbit.feature.settings.resources.api_keys_piefed_instance
import com.jassycliq.orbit.feature.settings.resources.api_keys_piefed_instance_example
import com.jassycliq.orbit.feature.settings.resources.api_keys_reddit
import com.jassycliq.orbit.feature.settings.resources.api_keys_reddit_help
import com.jassycliq.orbit.feature.settings.resources.api_keys_redirect_uri
import com.jassycliq.orbit.feature.settings.resources.api_keys_source
import com.jassycliq.orbit.feature.settings.resources.api_keys_source_help
import com.jassycliq.orbit.feature.settings.resources.api_keys_user_agent
import com.jassycliq.orbit.feature.settings.resources.api_keys_user_agent_example
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ApiKeysForm(draft: ApiCredentials, modifier: Modifier = Modifier, onChange: (ApiCredentials) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.space16)) {
        ServiceCard(
            title = stringResource(Res.string.api_keys_source),
            help = stringResource(Res.string.api_keys_source_help),
        ) {
            OrbitChoiceGroup(
                options = SourceKind.entries,
                selected = draft.source,
                label = { it.label() },
                modifier = Modifier.fillMaxWidth(),
                onSelect = { onChange(draft.copy(source = it)) },
            )
            instanceStrings(draft.source)?.let { strings ->
                KeyField(
                    label = stringResource(strings.label),
                    value = draft.instanceFor(draft.source),
                    placeholder = stringResource(strings.example),
                    keyboardType = KeyboardType.Uri,
                ) { onChange(draft.withInstance(draft.source, it)) }
                Text(
                    stringResource(strings.help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ServiceCard(
            title = stringResource(Res.string.api_keys_reddit),
            help = stringResource(Res.string.api_keys_reddit_help),
        ) {
            KeyField(stringResource(Res.string.api_keys_client_id), draft.redditClientId) { onChange(draft.copy(redditClientId = it)) }
            KeyField(stringResource(Res.string.api_keys_redirect_uri), draft.redditRedirectUri, keyboardType = KeyboardType.Uri) {
                onChange(draft.copy(redditRedirectUri = it))
            }
            KeyField(
                label = stringResource(Res.string.api_keys_user_agent),
                value = draft.redditUserAgent,
                placeholder = stringResource(Res.string.api_keys_user_agent_example),
            ) { onChange(draft.copy(redditUserAgent = it)) }
        }
        ServiceCard(
            title = stringResource(Res.string.api_keys_imgur),
            help = stringResource(Res.string.api_keys_imgur_help),
            content = { KeyField(stringResource(Res.string.api_keys_client_id), draft.imgurClientId) { onChange(draft.copy(imgurClientId = it)) } },
        )
    }
}

/** The instance field's texts for a federated source; null for Reddit, which has no instance to pick. */
private class InstanceStrings(val label: StringResource, val example: StringResource, val help: StringResource)

private fun instanceStrings(kind: SourceKind): InstanceStrings? = when (kind) {
    SourceKind.Reddit -> null
    SourceKind.Lemmy -> InstanceStrings(Res.string.api_keys_lemmy_instance, Res.string.api_keys_lemmy_instance_example, Res.string.api_keys_lemmy_help)
    SourceKind.PieFed -> InstanceStrings(Res.string.api_keys_piefed_instance, Res.string.api_keys_piefed_instance_example, Res.string.api_keys_piefed_help)
}

@Composable
private fun ServiceCard(title: String, help: String, content: @Composable () -> Unit) {
    OrbitCard(tone = OrbitCardTone.Low) {
        Column(Modifier.padding(Dimens.space16), verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(help, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
private fun KeyField(
    label: String,
    value: String,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Ascii,
    onValueChange: (String) -> Unit,
) {
    OrbitTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )
}
