package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import com.jassycliq.orbit.core.designsystem.components.OrbitChoiceGroup
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitInputChip
import com.jassycliq.orbit.core.designsystem.components.OrbitListItem
import com.jassycliq.orbit.core.designsystem.components.OrbitSwitch
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_add
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.model.CommentsTheme
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.comments_theme
import com.jassycliq.orbit.feature.settings.resources.filter_add_to
import com.jassycliq.orbit.feature.settings.resources.filter_remove
import com.jassycliq.orbit.feature.settings.resources.settings_links_off
import com.jassycliq.orbit.feature.settings.resources.settings_links_on
import com.jassycliq.orbit.feature.settings.resources.settings_links_partial
import com.jassycliq.orbit.feature.settings.resources.settings_links_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = Dimens.pagePadding, top = Dimens.space24, bottom = Dimens.space8),
    )
}

@Composable
fun NavigationRow(title: String, subtitle: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OrbitListItem(
        headline = title,
        supporting = subtitle,
        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        modifier = modifier,
        onClick = onClick,
    )
}

/** Whether Android sends Reddit links to Orbit, with a jump to the system page that changes it. */
@Composable
fun LinkHandlingRow(links: LinkHandling, modifier: Modifier = Modifier) {
    NavigationRow(
        title = stringResource(Res.string.settings_links_title),
        subtitle = when (links.enabledHosts) {
            0 -> stringResource(Res.string.settings_links_off)
            links.totalHosts -> stringResource(Res.string.settings_links_on)
            else -> stringResource(Res.string.settings_links_partial, links.enabledHosts, links.totalHosts)
        },
        modifier = modifier,
        onClick = links.openSettings,
    )
}

/** A whole-row switch: the row is the toggle, so TalkBack reads the title with its on/off state. */
@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onChange: (Boolean) -> Unit,
) {
    OrbitListItem(
        headline = title,
        supporting = subtitle,
        trailing = { OrbitSwitch(checked = checked, onCheckedChange = null) },
        modifier = modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
    )
}

/** An expressive connected button group for picking one option. */
@Composable
fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    onSelect: (T) -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        OrbitChoiceGroup(
            options = options,
            selected = selected,
            label = label,
            onSelect = onSelect,
            modifier = Modifier.padding(top = Dimens.space8),
        )
    }
}

/**
 * Apollo's Comments Theme: the choice of rail set, with the current theme's seven depth rails drawn under it
 * as they stack in a thread, so the pick shows before opening a post.
 */
@Composable
fun CommentsThemeRow(selected: CommentsTheme, modifier: Modifier = Modifier, onSelect: (CommentsTheme) -> Unit) {
    Column(modifier) {
        ChoiceRow(
            title = stringResource(Res.string.comments_theme),
            options = CommentsTheme.entries,
            selected = selected,
            label = { it.label() },
            onSelect = onSelect,
        )
        Row(Modifier.padding(horizontal = Dimens.pagePadding).padding(bottom = Dimens.space8).height(Dimens.space24)) {
            repeat(RAIL_COUNT) { level ->
                if (level > 0) Spacer(Modifier.width(Dimens.threadIndent - Dimens.threadRail))
                Spacer(Modifier.width(Dimens.threadRail).fillMaxHeight().background(OrbitColors.rail(level + 1)))
            }
        }
    }
}

private const val RAIL_COUNT = 7

/**
 * A list of filter entries as removable chips, with a field to add one. [normalize] cleans up what's typed
 * and returns null when it isn't valid (the Add button stays off).
 */
@Composable
fun FilterListEditor(
    title: String,
    hint: String,
    items: List<String>,
    normalize: (String) -> String?,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: (String) -> String = { it },
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val cleaned = normalize(draft)
    val add = {
        if (cleaned != null) {
            onAdd(cleaned)
            draft = ""
        }
    }
    Column(modifier.fillMaxWidth().padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (items.isNotEmpty()) {
            FlowRow(
                Modifier.fillMaxWidth().padding(top = Dimens.space8),
                horizontalArrangement = Arrangement.spacedBy(Dimens.space8),
            ) {
                items.forEach { item ->
                    OrbitInputChip(
                        label = label(item),
                        removeLabel = stringResource(Res.string.filter_remove, label(item)),
                        onRemove = { onRemove(item) },
                    )
                }
            }
        }
        OrbitTextField(
            value = draft,
            onValueChange = { draft = it },
            placeholder = stringResource(DsRes.string.action_add),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add() }),
            trailing = {
                OrbitIconButton(
                    onClick = add,
                    enabled = cleaned != null,
                    content = { Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.filter_add_to, title)) },
                )
            },
            modifier = Modifier.fillMaxWidth().padding(top = Dimens.space8),
        )
    }
}
