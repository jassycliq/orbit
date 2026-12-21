package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.ApiCredentials

@Composable
fun ApiKeysForm(draft: ApiCredentials, modifier: Modifier = Modifier, onChange: (ApiCredentials) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.space16)) {
        ServiceCard(
            title = "Reddit",
            help = "Reddit no longer issues new API keys. Use an existing \"installed app\" client ID, or the one " +
                "from an app you've authorized (the ID is in Reddit's \"You've authorized a new app\" email). The " +
                "redirect URI must exactly match the one registered for that client ID. Without a client ID, Orbit " +
                "can still browse read-only.",
        ) {
            KeyField("Client ID", draft.redditClientId) { onChange(draft.copy(redditClientId = it)) }
            KeyField("Redirect URI", draft.redditRedirectUri, keyboardType = KeyboardType.Uri) {
                onChange(draft.copy(redditRedirectUri = it))
            }
            KeyField(
                label = "User agent",
                value = draft.redditUserAgent,
                placeholder = "android:your.app.id:v1.0 (by /u/your_username)",
            ) { onChange(draft.copy(redditUserAgent = it)) }
        }
        ServiceCard(
            title = "Imgur",
            help = "Optional. Used for Imgur albums and uploads. Single Imgur images and GIFs work without it.",
        ) {
            KeyField("Client ID", draft.imgurClientId) { onChange(draft.copy(imgurClientId = it)) }
        }
    }
}

@Composable
private fun ServiceCard(title: String, help: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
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
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next, autoCorrectEnabled = false),
        modifier = Modifier.fillMaxWidth(),
    )
}
