package com.jassycliq.orbit.feature.settings

import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.OrbitChoiceGroup
import com.jassycliq.orbit.core.designsystem.components.SheetAction
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitInputChip
import com.jassycliq.orbit.core.designsystem.components.OrbitListItem
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingIndicator
import com.jassycliq.orbit.core.designsystem.components.OrbitSwitch
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_add
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.model.CommentsTheme
import com.jassycliq.orbit.core.model.FeedTarget
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.comments_theme
import com.jassycliq.orbit.feature.settings.resources.default_feed
import com.jassycliq.orbit.feature.settings.resources.default_feed_all
import com.jassycliq.orbit.feature.settings.resources.default_feed_community
import com.jassycliq.orbit.feature.settings.resources.default_feed_home
import com.jassycliq.orbit.feature.settings.resources.default_feed_popular
import com.jassycliq.orbit.feature.settings.resources.filter_add_to
import com.jassycliq.orbit.feature.settings.resources.filter_remove
import com.jassycliq.orbit.feature.settings.resources.settings_links_off
import com.jassycliq.orbit.feature.settings.resources.settings_links_on
import com.jassycliq.orbit.feature.settings.resources.settings_links_partial
import com.jassycliq.orbit.feature.settings.resources.settings_links_title
import com.jassycliq.orbit.feature.settings.resources.settings_search_clear
import com.jassycliq.orbit.feature.settings.resources.settings_search_empty
import com.jassycliq.orbit.feature.settings.resources.settings_search_empty_message
import com.jassycliq.orbit.feature.settings.resources.settings_search_hint
import com.jassycliq.orbit.core.designsystem.components.EmptyState
import com.jassycliq.orbit.core.designsystem.components.OrbitTextFieldStyle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import com.jassycliq.orbit.feature.settings.resources.api_keys
import com.jassycliq.orbit.feature.settings.resources.api_keys_reddit_missing
import com.jassycliq.orbit.feature.settings.resources.api_keys_reddit_set
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.jassycliq.orbit.core.designsystem.components.orbitSharedBounds
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector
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

/** A settings page's title: its row in the category list and the page's top bar (phones only; panes don't fly). */
internal data class SettingsTitleKey(val page: Any)

/** The API keys row at the top of the category list, saying whether Reddit has a client ID yet. */
@Composable
fun ApiKeysRow(configured: Boolean, selected: Boolean, flies: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OrbitListItem(
        headline = { Text(stringResource(Res.string.api_keys), modifier = if (flies) Modifier.orbitSharedBounds(SettingsTitleKey("api_keys")) else Modifier) },
        supporting = { Text(stringResource(if (configured) Res.string.api_keys_reddit_set else Res.string.api_keys_reddit_missing)) },
        leading = { Icon(Icons.Filled.Lock, contentDescription = null) },
        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        selected = selected,
        modifier = modifier,
        onClick = onClick,
    )
}

/** One category in the list: icon, name and what's on its page. */
@Composable
fun CategoryRow(category: SettingsCategory, selected: Boolean, flies: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OrbitListItem(
        headline = { Text(category.title(), modifier = if (flies) Modifier.orbitSharedBounds(SettingsTitleKey(category)) else Modifier) },
        supporting = { Text(category.summary()) },
        leading = { Icon(category.icon, contentDescription = null) },
        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        selected = selected,
        modifier = modifier,
        onClick = onClick,
    )
}

private val SettingsCategory.icon: ImageVector
    get() = when (this) {
        SettingsCategory.General -> Icons.Filled.Settings
        SettingsCategory.Appearance -> Icons.Filled.Face
        SettingsCategory.Posts -> Icons.AutoMirrored.Filled.List
        SettingsCategory.Comments -> Icons.Filled.Email
        SettingsCategory.Media -> Icons.Filled.PlayArrow
        SettingsCategory.Gestures -> Icons.Filled.ThumbUp
        SettingsCategory.Filters -> Icons.Filled.Warning
        SettingsCategory.AppLock -> Icons.Filled.Lock
    }

/** Search across every setting, at the top of the category list. */
@Composable
fun SettingsSearchField(query: String, modifier: Modifier = Modifier, onQueryChange: (String) -> Unit) {
    OrbitTextField(
        value = query,
        onValueChange = onQueryChange,
        style = OrbitTextFieldStyle.Search,
        leadingIcon = Icons.Filled.Search,
        placeholder = stringResource(Res.string.settings_search_hint),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        trailing = if (query.isEmpty()) {
            null
        } else {
            {
                OrbitIconButton(
                    onClick = { onQueryChange("") },
                    content = { Icon(Icons.Filled.Clear, contentDescription = stringResource(Res.string.settings_search_clear)) },
                )
            }
        },
        modifier = modifier.fillMaxWidth().padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8),
    )
}

/** No setting matches the search. */
@Composable
fun SearchEmpty(query: String, modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(Res.string.settings_search_empty, query),
        message = stringResource(Res.string.settings_search_empty_message),
        modifier = modifier.padding(vertical = Dimens.space24),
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

/**
 * A row that does something when tapped (no chevron: it doesn't open a page). Off, it's dimmed and reads as
 * disabled, with [subtitle] saying why.
 */
@Composable
fun ActionRow(title: String, subtitle: String?, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OrbitListItem(
        headline = title,
        supporting = subtitle,
        modifier = if (enabled) modifier else modifier.alpha(DISABLED_ALPHA).semantics { disabled() },
        onClick = onClick.takeIf { enabled },
    )
}

private const val DISABLED_ALPHA = 0.38f

/** A row that runs a check when tapped, with the loading indicator in place of a chevron while it runs. */
@Composable
fun UpdateCheckRow(title: String, subtitle: String, checking: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OrbitListItem(
        headline = title,
        supporting = subtitle,
        trailing = if (checking) ({ OrbitLoadingIndicator() }) else null,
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

/** A choice with too many options for a button group: the current one under the title, the rest in a sheet. */
@Composable
fun <T> SheetChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    NavigationRow(title = title, subtitle = label(selected), modifier = modifier, onClick = { open = true })
    if (open) {
        val labels = options.associateWith { label(it) }
        ActionSheet(
            title = title,
            actions = options.map { option -> SheetAction(label = labels.getValue(option), selected = option == selected, onClick = { onSelect(option) }) },
            onDismiss = { open = false },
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

/**
 * "Default Reddit to Load": the feed the Posts tab opens on. Offers Home, Popular, All and your favorites; any
 * feed (a multireddit too) can also be set from a long-press on the subreddit list.
 */
@Composable
fun DefaultFeedRow(current: DefaultFeed, favorites: List<String>, modifier: Modifier = Modifier, onSelect: (DefaultFeed) -> Unit) {
    var open by remember { mutableStateOf(false) }
    NavigationRow(title = stringResource(Res.string.default_feed), subtitle = defaultFeedLabel(current), modifier = modifier, onClick = { open = true })
    if (open) {
        val choices = buildList {
            add(DefaultFeed())
            add(DefaultFeed(FeedTarget.POPULAR))
            add(DefaultFeed(FeedTarget.ALL))
            favorites.forEach { add(DefaultFeed(it)) }
            if (current !in this) add(current)
        }
        ActionSheet(
            title = stringResource(Res.string.default_feed),
            actions = choices.map { feed -> SheetAction(label = defaultFeedLabel(feed), selected = feed == current, onClick = { onSelect(feed) }) },
            onDismiss = { open = false },
        )
    }
}

@Composable
private fun defaultFeedLabel(feed: DefaultFeed): String {
    val community = feed.community
    val title = feed.title
    return when {
        community == null -> stringResource(Res.string.default_feed_home)
        community.equals(FeedTarget.POPULAR, ignoreCase = true) -> stringResource(Res.string.default_feed_popular)
        community.equals(FeedTarget.ALL, ignoreCase = true) -> stringResource(Res.string.default_feed_all)
        title != null -> title
        else -> stringResource(Res.string.default_feed_community, community)
    }
}
