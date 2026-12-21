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
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.rotate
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
import com.jassycliq.orbit.core.designsystem.resources.account_service
import com.jassycliq.orbit.core.designsystem.resources.account_signed_out
import com.jassycliq.orbit.core.designsystem.resources.accounts
import com.jassycliq.orbit.core.designsystem.resources.accounts_hide
import com.jassycliq.orbit.core.designsystem.resources.accounts_show
import com.jassycliq.orbit.core.designsystem.resources.action_cancel
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.model.AccountChange
import com.jassycliq.orbit.core.model.AccountList
import com.jassycliq.orbit.core.model.SourceAccount
import com.jassycliq.orbit.core.model.SourceKind
import org.jetbrains.compose.resources.stringResource

/**
 * The account switcher as a bottom sheet: every signed-in account on every service. Shown from the Profile tab's
 * Accounts button and from a long-press on the Profile tab; the community list shows the same rows in place
 * ([AccountSwitcherSection]).
 */
@Composable
fun AccountSwitcherSheet(accounts: AccountList, onDismiss: () -> Unit, onChange: (AccountChange) -> Unit, onAdd: () -> Unit) {
    OrbitBottomSheet(onDismiss = onDismiss, title = stringResource(Res.string.accounts)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Dimens.space16),
            content = { AccountRows(accounts, onChange, onAdd) },
        )
    }
}

/**
 * The account switcher in place: a card with the account and service in use, which opens to every account on every
 * service and "Add account".
 */
@Composable
fun AccountSwitcherSection(
    accounts: AccountList,
    onChange: (AccountChange) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (expanded) HALF_TURN else 0f, OrbitMotion.fastSpatial(), label = "chevron") // not-ui-text: animation label
    val toggleLabel = stringResource(if (expanded) Res.string.accounts_hide else Res.string.accounts_show)
    OrbitCard(modifier.fillMaxWidth().animateContentSize(OrbitMotion.defaultSpatial())) {
        OrbitListItem(
            headline = accounts.active?.let { "u/${it.username}" } ?: stringResource(Res.string.account_signed_out),
            supporting = serviceLabel(accounts.source, accounts.instance),
            leading = { AccountIcon(active = accounts.active != null) },
            trailing = { Icon(Icons.Filled.KeyboardArrowDown, toggleLabel, Modifier.rotate(turn)) },
            transparent = true,
            onClick = { expanded = !expanded },
        )
        if (expanded) {
            OrbitDivider()
            AccountRows(
                accounts = accounts,
                onChange = {
                    // Picked: the card goes back to showing the one in use.
                    if (it is AccountChange.SwitchTo) expanded = false
                    onChange(it)
                },
                onAdd = onAdd,
            )
        }
    }
}

/** Tap an account to switch to it, ••• to reorder or sign it out, and "Add account" for another one. */
@Composable
private fun AccountRows(accounts: AccountList, onChange: (AccountChange) -> Unit, onAdd: () -> Unit) {
    var confirmSignOut by remember { mutableStateOf<SourceAccount?>(null) }
    Column {
        accounts.accounts.forEachIndexed { index, account ->
            val active = account == accounts.active
            OrbitListItem(
                headline = "u/${account.username}",
                supporting = serviceLabel(account.source, account.instance),
                leading = { AccountIcon(active) },
                trailing = {
                    AccountRowMenu(
                        active = active,
                        canMoveUp = index > 0,
                        canMoveDown = index < accounts.accounts.lastIndex,
                        onMoveUp = { onChange(AccountChange.Move(index, index - 1)) },
                        onMoveDown = { onChange(AccountChange.Move(index, index + 1)) },
                        onRemove = { confirmSignOut = account },
                    )
                },
                transparent = true,
                onClick = { onChange(AccountChange.SwitchTo(account)) },
            )
        }
        OrbitListItem(
            headline = stringResource(Res.string.account_add),
            leading = { Icon(Icons.Filled.Add, contentDescription = null) },
            transparent = true,
            onClick = onAdd,
        )
    }
    confirmSignOut?.let { account ->
        OrbitAlertDialog(
            title = stringResource(Res.string.account_sign_out_title, account.username),
            message = stringResource(Res.string.account_sign_out_message),
            confirmLabel = stringResource(Res.string.account_sign_out),
            onConfirm = {
                confirmSignOut = null
                onChange(AccountChange.SignOut(account))
            },
            dismissLabel = stringResource(Res.string.action_cancel),
            onDismiss = { confirmSignOut = null },
            destructive = true,
        )
    }
}

@Composable
private fun AccountIcon(active: Boolean) {
    Icon(
        Icons.Filled.AccountCircle,
        contentDescription = null,
        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** "Lemmy · lemmy.world", or just "Reddit". */
@Composable
private fun serviceLabel(source: SourceKind, instance: String): String =
    if (instance.isEmpty()) source.label() else stringResource(Res.string.account_service, source.label(), instance)

private const val HALF_TURN = 180f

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
