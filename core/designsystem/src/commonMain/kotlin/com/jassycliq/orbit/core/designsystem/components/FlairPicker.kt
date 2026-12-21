package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.flair_picker_title
import com.jassycliq.orbit.core.model.FlairTemplate
import org.jetbrains.compose.resources.stringResource

/**
 * An open flair picker: [templates] from [community], for your own post ([postId]) or, when that is null,
 * your user flair there.
 */
@Immutable
data class FlairPicker(val community: String, val templates: List<FlairTemplate>, val postId: String? = null)

/** Apollo's Set Flair / Set User Flair: the community's templates as a sheet; [current] is checked. */
@Composable
fun FlairPickerSheet(picker: FlairPicker, onPick: (FlairTemplate) -> Unit, onDismiss: () -> Unit, current: String? = null) {
    ActionSheet(
        title = stringResource(Res.string.flair_picker_title),
        onDismiss = onDismiss,
        actions = picker.templates.map { template ->
            SheetAction(label = template.text, selected = template.text == current) { onPick(template) }
        },
    )
}
