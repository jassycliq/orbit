package com.jassycliq.orbit.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.theme.Dimens

@Composable
fun SignedOutCard(working: Boolean, onSignIn: () -> Unit, onOpenKeys: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(Dimens.space24), verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            Text("Sign in to Reddit", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Voting, saving, your subscriptions and inbox need a Reddit account. Orbit signs in with the client " +
                    "ID you set under API keys.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onSignIn, enabled = !working) { Text("Sign in") }
                OutlinedButton(onClick = onOpenKeys) { Text("API keys") }
                if (working) LoadingIndicator(Modifier.size(40.dp))
            }
        }
    }
}

@Composable
fun SignedInCard(username: String, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Row(
            Modifier.padding(Dimens.space24),
            horizontalArrangement = Arrangement.spacedBy(Dimens.space16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.AccountCircle, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text("u/$username", style = MaterialTheme.typography.titleLarge)
                Text("Signed in", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onSignOut) { Text("Sign out") }
        }
    }
}

/** Desktop fallback: Reddit's consent page opened in the system browser; paste where it redirected. */
@Composable
fun PasteRedirectCard(working: Boolean, onSubmit: (String) -> Unit, modifier: Modifier = Modifier) {
    var url by remember { mutableStateOf("") }
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.space16), verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            Text("Finish signing in", style = MaterialTheme.typography.titleMedium)
            Text(
                "After you allow access in the browser, copy the full address it redirected to (it starts with your " +
                    "redirect URI) and paste it here.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(url, { url = it }, label = { Text("Redirect URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { onSubmit(url) }, enabled = url.isNotBlank() && !working) { Text("Finish") }
        }
    }
}
