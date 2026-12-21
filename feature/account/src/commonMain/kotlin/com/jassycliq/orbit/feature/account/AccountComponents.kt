package com.jassycliq.orbit.feature.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.ProfileSection

@Composable
fun SignedOutCard(working: Boolean, onSignIn: () -> Unit, modifier: Modifier = Modifier, onOpenKeys: () -> Unit) {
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
fun SignedInCard(username: String, accountCount: Int, modifier: Modifier = Modifier, onOpenSwitcher: () -> Unit) {
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Row(
            Modifier.padding(Dimens.space24),
            horizontalArrangement = Arrangement.spacedBy(Dimens.space16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.AccountCircle, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text("u/$username", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (accountCount > 1) "$accountCount accounts signed in" else "Signed in",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = onOpenSwitcher) { Text("Accounts") }
        }
    }
}

/** Your own profile's lists, as in Apollo's Profile tab: Overview, Posts, Comments, Saved, Upvoted, Hidden, Friends, Recently Read. */
@Composable
fun ProfileSectionsCard(modifier: Modifier = Modifier, onOpen: (ProfileSection) -> Unit) {
    Card(modifier.fillMaxWidth()) {
        ProfileSection.visibleFor(isSelf = true).forEach { section ->
            ListItem(
                headlineContent = { Text(section.label) },
                leadingContent = { Icon(section.icon(), null) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { onOpen(section) },
            )
        }
    }
}

private fun ProfileSection.icon(): ImageVector = when (this) {
    ProfileSection.Overview -> Icons.Filled.Person
    ProfileSection.Posts -> Icons.AutoMirrored.Filled.List
    ProfileSection.Comments -> Icons.Filled.Edit
    ProfileSection.Saved -> Icons.Filled.Star
    ProfileSection.Upvoted -> Icons.Filled.ThumbUp
    ProfileSection.Hidden -> Icons.Filled.Close
    ProfileSection.Friends -> Icons.Filled.Face
    ProfileSection.RecentlyRead -> Icons.Filled.DateRange
}

/** Desktop fallback: Reddit's consent page opened in the system browser; paste where it redirected. */
@Composable
fun PasteRedirectCard(working: Boolean, modifier: Modifier = Modifier, onSubmit: (String) -> Unit) {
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
