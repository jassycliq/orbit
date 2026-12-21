package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.SavedCategories

/**
 * Apollo's saved-category picker, opened from the "Saved!" toast's Category button: pick a category for a
 * saved item, make a new one, or delete one (its items stay saved). [onAssign] gets null for "None".
 */
@Composable
fun SavedCategoryDialog(
    categories: List<String>,
    current: String?,
    onAssign: (String?) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by rememberSaveable { mutableStateOf("") }
    val normalized = SavedCategories.normalize(newName)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved category") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CategoryOption("None", selected = current == null) { onAssign(null) }
                categories.forEach { category ->
                    CategoryOption(
                        category,
                        selected = current.equals(category, ignoreCase = true),
                        onDelete = { onDelete(category) },
                    ) { onAssign(category) }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(SavedCategories.MAX_LENGTH) },
                    label = { Text("New category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = Dimens.space12),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = normalized != null, onClick = { onAssign(normalized) }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CategoryOption(label: String, selected: Boolean, onDelete: (() -> Unit)? = null, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onDelete != null) {
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete $label") }
        }
    }
}
