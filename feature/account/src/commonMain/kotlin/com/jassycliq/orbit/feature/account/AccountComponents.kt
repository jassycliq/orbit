package com.jassycliq.orbit.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.OrbitButton
import com.jassycliq.orbit.core.designsystem.components.OrbitOutlinedButton
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.designsystem.components.throttledClickable
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.accounts
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.feature.account.resources.Res
import com.jassycliq.orbit.feature.account.resources.account_api_keys
import com.jassycliq.orbit.feature.account.resources.account_cancel
import com.jassycliq.orbit.feature.account.resources.account_finish
import com.jassycliq.orbit.feature.account.resources.account_finish_message
import com.jassycliq.orbit.feature.account.resources.account_finish_title
import com.jassycliq.orbit.feature.account.resources.account_password
import com.jassycliq.orbit.feature.account.resources.account_password_message
import com.jassycliq.orbit.feature.account.resources.account_redirect_url
import com.jassycliq.orbit.feature.account.resources.account_sign_in
import com.jassycliq.orbit.feature.account.resources.account_sign_in_message
import com.jassycliq.orbit.feature.account.resources.account_sign_in_title
import com.jassycliq.orbit.feature.account.resources.account_signed_in
import com.jassycliq.orbit.feature.account.resources.account_signed_in_count
import com.jassycliq.orbit.feature.account.resources.account_two_factor
import com.jassycliq.orbit.feature.account.resources.account_username
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SignedOutCard(sourceName: String, working: Boolean, onSignIn: () -> Unit, modifier: Modifier = Modifier, onOpenKeys: () -> Unit) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(Dimens.space24), verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            Text(stringResource(Res.string.account_sign_in_title, sourceName), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(Res.string.account_sign_in_message),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8), verticalAlignment = Alignment.CenterVertically) {
                OrbitButton(onClick = onSignIn, loading = working, content = { Text(stringResource(Res.string.account_sign_in)) })
                OrbitOutlinedButton(onClick = onOpenKeys, content = { Text(stringResource(Res.string.account_api_keys)) })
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
                    if (accountCount > 1) pluralStringResource(Res.plurals.account_signed_in_count, accountCount, accountCount) else stringResource(Res.string.account_signed_in),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OrbitOutlinedButton(onClick = onOpenSwitcher, content = { Text(stringResource(DsRes.string.accounts)) })
        }
    }
}

/** Your own profile's lists, as in Apollo's Profile tab: Overview, Posts, Comments, Saved, Upvoted, Hidden, Friends, Recently Read. */
@Composable
fun ProfileSectionsCard(sections: List<ProfileSection>, modifier: Modifier = Modifier, onOpen: (ProfileSection) -> Unit) {
    Card(modifier.fillMaxWidth()) {
        sections.forEach { section ->
            ListItem(
                headlineContent = { Text(section.label()) },
                leadingContent = { Icon(section.icon(), null) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.throttledClickable { onOpen(section) },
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
            Text(stringResource(Res.string.account_finish_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(Res.string.account_finish_message),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(url, { url = it }, label = { Text(stringResource(Res.string.account_redirect_url)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OrbitButton(
                onClick = { onSubmit(url) },
                enabled = url.isNotBlank(),
                loading = working,
                content = { Text(stringResource(Res.string.account_finish)) },
            )
        }
    }
}

/**
 * Sign-in for sources that take a username and password (Lemmy). [onCancel] is set when adding another
 * account, so the form can be closed.
 */
@Composable
fun PasswordSignInCard(
    sourceName: String,
    working: Boolean,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null,
    onOpenKeys: () -> Unit,
    onSubmit: (username: String, password: String, twoFactorCode: String) -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    val canSubmit = username.isNotBlank() && password.isNotEmpty() && !working
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.space16), verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
            Text(stringResource(Res.string.account_sign_in_title, sourceName), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(Res.string.account_password_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text(stringResource(Res.string.account_username)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next, autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(Res.string.account_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next, autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter(Char::isDigit) },
                label = { Text(stringResource(Res.string.account_two_factor)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (canSubmit) onSubmit(username, password, code) }),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.space8), verticalAlignment = Alignment.CenterVertically) {
                OrbitButton(
                    onClick = { onSubmit(username, password, code) },
                    enabled = canSubmit,
                    loading = working,
                    content = { Text(stringResource(Res.string.account_sign_in)) },
                )
                if (onCancel != null) {
                    OrbitOutlinedButton(onClick = onCancel, content = { Text(stringResource(Res.string.account_cancel)) })
                } else {
                    OrbitOutlinedButton(onClick = onOpenKeys, content = { Text(stringResource(Res.string.account_api_keys)) })
                }
            }
        }
    }
}
