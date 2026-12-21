package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import kotlinx.coroutines.launch

/**
 * One row of an [ActionSheet]. [selected] marks the current choice in a picker (a check at the end);
 * [destructive] draws the row in the error color, for actions such as Delete or Block.
 */
data class SheetAction(
    val label: String,
    val icon: ImageVector? = null,
    val supportingText: String? = null,
    val selected: Boolean = false,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Orbit's one action menu: a bottom sheet of icon rows (Apollo checklist section 3), used for every •••,
 * sort and options menu so they look the same everywhere and the choices land in thumb reach.
 *
 * Tapping a row closes the sheet first and then runs the action, so an action may open a follow-up sheet
 * (a time range after a sort, a confirmation after Delete) without the two stacking.
 */
@Composable
fun ActionSheet(
    actions: List<SheetAction>,
    onDismiss: () -> Unit,
    title: String? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = Dimens.space16),
        ) {
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8),
                )
            }
            actions.forEach { action ->
                ActionSheetRow(action) {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        onDismiss()
                        action.onClick()
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionSheetRow(action: SheetAction, onClick: () -> Unit) {
    val color = if (action.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val iconColor = when {
        action.destructive -> MaterialTheme.colorScheme.error
        action.selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    ListItem(
        headlineContent = { Text(action.label) },
        supportingContent = action.supportingText?.let { { Text(it) } },
        leadingContent = action.icon?.let { icon -> { Icon(icon, contentDescription = null) } },
        trailingContent = if (action.selected) {
            { Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            headlineColor = color,
            leadingIconColor = iconColor,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { selected = action.selected }
            .clickable(role = Role.Button, onClick = onClick),
    )
}

/**
 * The ••• button that opens an [ActionSheet]. [actions] is built only when the sheet opens, so it can read
 * the latest state; it is composable so labels can come from string resources.
 */
@Composable
fun ActionSheetButton(
    contentDescription: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.MoreVert,
    title: String? = null,
    actions: @Composable () -> List<SheetAction>,
) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }, modifier = modifier, content = { Icon(icon, contentDescription) })
    if (open) ActionSheet(actions = actions(), onDismiss = { open = false }, title = title)
}
