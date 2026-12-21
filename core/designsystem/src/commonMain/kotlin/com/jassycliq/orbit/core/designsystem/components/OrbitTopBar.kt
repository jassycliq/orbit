package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar // ds-wrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar // ds-wrapper
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_back
import com.jassycliq.orbit.core.designsystem.resources.action_close
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import org.jetbrains.compose.resources.stringResource

/** [OrbitTopBar] sizes: a single row, or M3 Expressive's large flexible bar that collapses into one. */
enum class OrbitTopBarSize { Small, Large }

/** The leading control of an [OrbitTopBar]. */
enum class OrbitNavigation { Back, Close }

/**
 * Orbit's top app bar. Titles and subtitles are plain text so every screen gets the same type scale and
 * ellipsis ([titleModifier] carries a shared-element key onto the title); [onNavigate] draws the standard Back (or Close) button with its label from the design system.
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
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
        )
        OrbitTopBarSize.Large -> LargeFlexibleTopAppBar(
            title = { titleText(2) },
            subtitle = subtitle?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            scrollBehavior = scrollBehavior,
        )
    }
}

/** The bar's title; tappable with a trailing ▾ when [onClick] is set (48dp tall, so it's a real touch target). */
@Composable
private fun TitleText(
    title: String,
    maxLines: Int,
    modifier: Modifier,
    onClick: (() -> Unit)?,
    clickLabel: String?,
) {
    if (onClick == null) {
        Text(title, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier)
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
        )
        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
    }
}

@Composable
private fun NavigationButton(navigation: OrbitNavigation, onClick: () -> Unit) {
    val (icon, label) = when (navigation) {
        OrbitNavigation.Back -> Icons.AutoMirrored.Filled.ArrowBack to Res.string.action_back
        OrbitNavigation.Close -> Icons.Filled.Close to Res.string.action_close
    }
    OrbitIconButton(onClick = onClick, content = { Icon(icon, contentDescription = stringResource(label)) })
}
