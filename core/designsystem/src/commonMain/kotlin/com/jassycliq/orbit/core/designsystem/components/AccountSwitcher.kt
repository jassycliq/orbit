package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.account_active
import com.jassycliq.orbit.core.designsystem.resources.account_add
import com.jassycliq.orbit.core.designsystem.resources.account_move_down
import com.jassycliq.orbit.core.designsystem.resources.account_move_up
import com.jassycliq.orbit.core.designsystem.resources.account_options
import com.jassycliq.orbit.core.designsystem.resources.account_sign_out
import com.jassycliq.orbit.core.designsystem.resources.account_sign_out_message
import com.jassycliq.orbit.core.designsystem.resources.account_sign_out_title
import com.jassycliq.orbit.core.designsystem.resources.accounts
import com.jassycliq.orbit.core.designsystem.resources.action_cancel
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.Accounts
import org.jetbrains.compose.resources.stringResource

/**
 * Apollo's account switcher as a bottom sheet: tap an account to make it active, ••• to reorder or sign it
 * out, and "Add account" to sign in another one. Shown from the Profile tab's Accounts button and from a
 * long-press on the Profile tab.
 */
@Composable
fun AccountSwitcherSheet(
    accounts: Accounts,
    onDismiss: () -> Unit,
    onSwitch: (String) -> Unit,
    onAdd: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onRemove: (String) -> Unit,
) {
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    OrbitBottomSheet(onDismiss = onDismiss, title = stringResource(Res.string.accounts)) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Dimens.space16)) {
            accounts.usernames.forEachIndexed { index, name ->
                val active = name == accounts.active
                OrbitListItem(
                    headline = "u/$name",
                    leading = {
                        Icon(
                            Icons.Filled.AccountCircle,
                            null,
                            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailing = {
                        AccountRowMenu(
                            active = active,
                            canMoveUp = index > 0,
                            canMoveDown = index < accounts.usernames.lastIndex,
                            onMoveUp = { onMove(index, index - 1) },
                            onMoveDown = { onMove(index, index + 1) },
                            onRemove = { confirmRemove = name },
                        )
                    },
                    transparent = true,
                    onClick = { onSwitch(name) },
                )
            }
            OrbitListItem(
                headline = stringResource(Res.string.account_add),
                leading = { Icon(Icons.Filled.Add, contentDescription = null) },
                transparent = true,
                onClick = onAdd,
            )
        }
    }
    confirmRemove?.let { name ->
        OrbitAlertDialog(
            title = stringResource(Res.string.account_sign_out_title, name),
            message = stringResource(Res.string.account_sign_out_message),
            confirmLabel = stringResource(Res.string.account_sign_out),
            onConfirm = {
                confirmRemove = null
                onRemove(name)
            },
            dismissLabel = stringResource(Res.string.action_cancel),
            onDismiss = { confirmRemove = null },
            destructive = true,
        )
    }
}

@Composable
private fun AccountRowMenu(
    active: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (active) Icon(Icons.Filled.Check, stringResource(Res.string.account_active), tint = MaterialTheme.colorScheme.primary)
        ActionSheetButton(contentDescription = stringResource(Res.string.account_options)) {
            buildList {
                if (canMoveUp) add(SheetAction(stringResource(Res.string.account_move_up), Icons.Filled.KeyboardArrowUp, onClick = onMoveUp))
                if (canMoveDown) add(SheetAction(stringResource(Res.string.account_move_down), Icons.Filled.KeyboardArrowDown, onClick = onMoveDown))
                add(SheetAction(stringResource(Res.string.account_sign_out), Icons.AutoMirrored.Filled.ExitToApp, destructive = true, onClick = onRemove))
            }
        }
    }
}
