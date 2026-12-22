package com.jassycliq.orbit.core.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.video
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.media.resources.Res
import com.jassycliq.orbit.core.media.resources.media_badge_album
import com.jassycliq.orbit.core.media.resources.media_badge_gif
import com.jassycliq.orbit.core.media.resources.media_image_count
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What [media] is, over its picture: a play button on a video that isn't [playing], GIF, album, or how many images. */
@Composable
fun MediaBadge(media: Media, playing: Boolean, modifier: Modifier = Modifier) {
    val label = when (media) {
        is Media.Gallery -> pluralStringResource(Res.plurals.media_image_count, media.images.size, media.images.size)
        is Media.Video -> if (media.isGif) stringResource(Res.string.media_badge_gif) else null
        is Media.Image -> if (media.animated) stringResource(Res.string.media_badge_gif) else null
        is Media.Hosted -> if (media.host == MediaHost.ImgurAlbum) stringResource(Res.string.media_badge_album) else null
        else -> null
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Dimens.space4)) {
        if ((media is Media.Video && !media.isGif && !playing) || (media is Media.Hosted && media.host != MediaHost.ImgurAlbum)) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f),
                content = { Icon(Icons.Filled.PlayArrow, stringResource(DsRes.string.video), Modifier.padding(Dimens.space8), tint = MaterialTheme.colorScheme.inverseOnSurface) },
            )
        }
        if (label != null) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f),
                content = { Text(label, Modifier.padding(horizontal = Dimens.space8, vertical = Dimens.space4), color = MaterialTheme.colorScheme.inverseOnSurface, style = MaterialTheme.typography.labelMedium) },
            )
        }
    }
}
