package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TopAppBar // ds-wrapper
import androidx.compose.material3.TopAppBarDefaults // ds-wrapper
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TwoRowsTopAppBar // ds-wrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_back
import com.jassycliq.orbit.core.designsystem.resources.action_close
import com.jassycliq.orbit.core.designsystem.resources.action_communities
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import org.jetbrains.compose.resources.stringResource

/** [OrbitTopBar] sizes: a single row, or M3 Expressive's large flexible bar that collapses into one. */
enum class OrbitTopBarSize { Small, Large }

/** The leading control of an [OrbitTopBar]. [Communities] opens the community list beside the default feed. */
enum class OrbitNavigation { Back, Close, Communities }

/**
 * Orbit's top app bar. Titles and subtitles are plain text so every screen gets the same type scale and
 * ellipsis ([titleModifier] carries a shared-element key onto the title); [onNavigate] draws the standard Back (or [navigation]'s other) button with its label from the design system.
 * [actions] holds the bar's trailing icon buttons and sheet buttons. With [onTitleClick] the title gets a ▾ and
 * opens something (the feed's Jump Bar), announced to TalkBack as [titleClickLabel].
 */
@Composable
fun OrbitTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleModifier: Modifier = Modifier,
    size: OrbitTopBarSize = OrbitTopBarSize.Small,
    navigation: OrbitNavigation = OrbitNavigation.Back,
    onNavigate: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    onTitleClick: (() -> Unit)? = null,
    titleClickLabel: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val titleText = @Composable { maxLines: Int -> TitleText(title, maxLines, titleModifier, onTitleClick, titleClickLabel) }
    val navigationIcon = @Composable { if (onNavigate != null) NavigationButton(navigation, onNavigate) }
    // Tapping the bar itself (not its buttons or title link) scrolls to the top: Android's status-bar tap.
    val barModifier = modifier.scrollToTopOnTap()
    when (size) {
        OrbitTopBarSize.Small -> TopAppBar(
            title = {
                Column {
                    titleText(1)
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            modifier = barModifier,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
        )
        OrbitTopBarSize.Large -> LargeTopBar(
            title = title,
            subtitle = subtitle,
            titleModifier = titleModifier,
            onTitleClick = onTitleClick,
            titleClickLabel = titleClickLabel,
            modifier = barModifier,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
        )
    }
}

/**
 * M3 Expressive's large flexible bar, whose title travels into the toolbar row as it collapses
 * ([CollapsingTitle]) instead of crossfading with a second copy.
 */
@Composable
private fun LargeTopBar(
    title: String,
    subtitle: String?,
    titleModifier: Modifier,
    onTitleClick: (() -> Unit)?,
    titleClickLabel: String?,
    modifier: Modifier,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    scrollBehavior: TopAppBarScrollBehavior?,
) {
    val travel = scrollBehavior?.let { rememberCollapsingTitle(it.state) }
    // The bar composes both titles (one hidden); only the one showing carries [titleModifier], so a shared
    // element flies to the big title on an expanded bar instead of the hidden toolbar one.
    val showsExpanded by remember(scrollBehavior) { derivedStateOf { (scrollBehavior?.state?.collapsedFraction ?: 0f) < 0.5f } }
    val typography = MaterialTheme.typography
    val dropDown = if (onTitleClick != null) rememberVectorPainter(Icons.Filled.ArrowDropDown) else null
    TwoRowsTopAppBar(
        title = { expanded ->
            TitleSlot(travel, travel?.title, expanded, if (expanded) typography.displaySmall else typography.titleLarge, last = subtitle == null) {
                TitleText(
                    title = title,
                    maxLines = if (expanded) 2 else 1,
                    modifier = (if (expanded == showsExpanded) titleModifier else Modifier).then(travel?.title?.modifier(expanded) ?: Modifier),
                    onClick = onTitleClick,
                    clickLabel = titleClickLabel,
                    iconModifier = travel?.icon?.modifier(expanded) ?: Modifier,
                    onLines = if (expanded && travel != null) { lines -> travel.expandedTitleLines = lines } else null,
                )
            }
        },
        subtitle = subtitle?.let {
            { expanded ->
                TitleSlot(
                    travel = travel,
                    part = travel?.subtitle,
                    expanded = expanded,
                    style = if (expanded) typography.titleMedium else typography.labelMedium,
                    last = true,
                    // The expanded title's line sits above the subtitle in the same row.
                    row = SubtitleRowHeight,
                    above = with(LocalDensity.current) { typography.displaySmall.lineHeight.toDp() },
                    content = { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = travel?.subtitle?.modifier(expanded) ?: Modifier) },
                )
            }
        },
        modifier = if (travel != null) modifier.collapsingTitle(travel, title, subtitle, dropDown) else modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        collapsedHeight = TopAppBarDefaults.LargeAppBarCollapsedHeight,
        expandedHeight = if (subtitle != null) {
            TopAppBarDefaults.LargeFlexibleAppBarWithSubtitleExpandedHeight
        } else {
            TopAppBarDefaults.LargeFlexibleAppBarWithoutSubtitleExpandedHeight
        },
        scrollBehavior = scrollBehavior,
    )
}

/**
 * One row's copy of the title or subtitle in [style]: it tells [travel] how it looks there, and hides while the
 * travelling copy draws. The [last] line of the expanded row keeps M3's spacing from its baseline to the bar's edge.
 */
@Composable
private fun TitleSlot(
    travel: CollapsingTitle?,
    part: CollapsingTitle.Slot?,
    expanded: Boolean,
    style: TextStyle,
    last: Boolean,
    row: Dp = TitleRowHeight,
    above: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val color = LocalContentColor.current
    if (part != null) SideEffect { part.style(expanded, style.merge(color = color)) }
    Box(
        modifier = Modifier
            .then(if (travel != null) Modifier.hiddenWhileTravelling(travel) else Modifier)
            .then(if (expanded && last) Modifier.largeTitleBottomPadding(row, above) else Modifier),
        content = { ProvideTextStyle(style, content) },
    )
}

/**
 * M3's large-bar spacing from the expanded title's (or subtitle's) baseline to the bar's bottom edge, shrunk
 * when the row has no room for it, as M3's own large bar does. It's added below the text in the slot's size, so
 * the bar's row (which bottom-aligns its title) never grows to fit it. This line may take the expanded [row]'s
 * height less the text [above] it.
 */
private fun Modifier.largeTitleBottomPadding(row: Dp, above: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val baseline = placeable[LastBaseline].takeIf { it != AlignmentLine.Unspecified } ?: placeable.height
    val padding = (LargeTitleBottomPadding.roundToPx() - (placeable.height - baseline)).coerceAtLeast(0)
    val room = row.roundToPx() - above.roundToPx()
    val height = (placeable.height + padding).coerceAtMost(maxOf(room, placeable.height))
    layout(placeable.width, height) { placeable.place(0, 0) }
}

private val LargeTitleBottomPadding = 28.dp

/** The expanded row's height (the whole expanded bar minus its toolbar row), without and with a subtitle. */
private val TitleRowHeight = TopAppBarDefaults.LargeFlexibleAppBarWithoutSubtitleExpandedHeight - TopAppBarDefaults.LargeAppBarCollapsedHeight
private val SubtitleRowHeight = TopAppBarDefaults.LargeFlexibleAppBarWithSubtitleExpandedHeight - TopAppBarDefaults.LargeAppBarCollapsedHeight

/** The bar's title; tappable with a trailing ▾ when [onClick] is set (48dp tall, so it's a real touch target). */
@Composable
private fun TitleText(
    title: String,
    maxLines: Int,
    modifier: Modifier,
    onClick: (() -> Unit)?,
    clickLabel: String?,
    iconModifier: Modifier = Modifier,
    onLines: ((Int) -> Unit)? = null,
) {
    val reportLines: (TextLayoutResult) -> Unit = { onLines?.invoke(it.lineCount) }
    if (onClick == null) {
        Text(title, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier, onTextLayout = reportLines)
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = Dimens.touchTarget)
            .throttledClickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick),
    ) {
        Text(
            title,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.weight(1f, fill = false),
            onTextLayout = reportLines,
        )
        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = iconModifier)
    }
}

@Composable
private fun NavigationButton(navigation: OrbitNavigation, onClick: () -> Unit) {
    val (icon, label) = when (navigation) {
        OrbitNavigation.Back -> Icons.AutoMirrored.Filled.ArrowBack to Res.string.action_back
        OrbitNavigation.Close -> Icons.Filled.Close to Res.string.action_close
        OrbitNavigation.Communities -> Icons.Filled.Menu to Res.string.action_communities
    }
    OrbitIconButton(onClick = onClick, content = { Icon(icon, contentDescription = stringResource(label)) })
}
