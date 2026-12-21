package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_favorite
import com.jassycliq.orbit.core.designsystem.resources.action_subscribe
import com.jassycliq.orbit.core.designsystem.resources.action_unfavorite
import com.jassycliq.orbit.core.designsystem.resources.action_unsubscribe
import com.jassycliq.orbit.core.designsystem.resources.community_label
import com.jassycliq.orbit.core.designsystem.resources.community_members
import com.jassycliq.orbit.core.designsystem.resources.community_online
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.compactCount
import org.jetbrains.compose.resources.stringResource

/**
 * Apollo's subreddit header: banner (when [showBanner] and the community has one), icon, name, member and online
 * counts, and the Subscribe and Favorite toggles. [onSubscribe] null hides Subscribe (signed out, or a source
 * without it); [onClick] opens the Sidebar.
 */
@Composable
fun CommunityHeader(
    info: CommunityInfo,
    favorite: Boolean,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    subscribing: Boolean = false,
    showBanner: Boolean = false,
    onSubscribe: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val community = info.community
    Column(modifier.fillMaxWidth()) {
        if (showBanner && info.bannerUrl != null) {
            RemoteImage(info.bannerUrl, null, Modifier.fillMaxWidth().aspectRatio(BANNER_RATIO))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.space12),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.throttledClickable(role = Role.Button, onClick = onClick) else Modifier)
                .padding(horizontal = Dimens.pagePadding, vertical = Dimens.space12),
        ) {
            Box(Modifier.size(Dimens.touchTarget).clip(CircleShape), content = { RemoteImage(community.iconUrl, null, Modifier.size(Dimens.touchTarget)) })
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.community_label, community.name),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val counts = listOfNotNull(
                    stringResource(Res.string.community_members, compactCount(community.subscribers.toIntCapped())),
                    info.activeUsers?.let { stringResource(Res.string.community_online, compactCount(it.toIntCapped())) },
                ).joinToString(" · ")
                Text(counts, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OrbitIconButton(
                onClick = onFavorite,
                content = {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = stringResource(if (favorite) Res.string.action_unfavorite else Res.string.action_favorite),
                        tint = if (favorite) OrbitColors.Save else MaterialTheme.colorScheme.outlineVariant,
                    )
                },
            )
            if (onSubscribe != null) {
                val label = stringResource(if (info.isSubscribed) Res.string.action_unsubscribe else Res.string.action_subscribe)
                if (info.isSubscribed) {
                    OrbitOutlinedButton(onClick = onSubscribe, loading = subscribing, content = { Text(label) })
                } else {
                    OrbitFilledTonalButton(onClick = onSubscribe, loading = subscribing, content = { Text(label) })
                }
            }
        }
    }
}

private fun Long.toIntCapped(): Int = coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

private const val BANNER_RATIO = 3f
