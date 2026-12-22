package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import com.jassycliq.orbit.core.designsystem.theme.Dimens

/** How far an [OrbitTextLink]'s tap area reaches past its text. */
enum class LinkReach {
    /**
     * A full 48dp-tall slot of its own, with room on both sides: for links that sit next to each other
     * with nothing tappable behind them, like the r/ and u/ links in the post page header.
     */
    Slot,

    /**
     * The text plus 4dp above and below, and no further. Compose normally widens any tap area smaller than 48dp,
     * which inside a tappable row lets the link take taps aimed at the row (the title, the thumbnail).
     * Inline links turn that widening off, so a tap that misses the text opens the row.
     */
    Inline,
}

/**
 * An r/subreddit or u/user link inside text-like metadata, with throttleFirst on the tap and a tap area
 * sized by [reach] (see `design/AUDIT.md` T1 and T2).
 *
 * [textModifier] goes on the text itself, so a shared element (`orbitSharedBounds`) matches the glyphs
 * rather than the padded tap area; [modifier] goes on the tap area. [textFrame] draws the text it's given inside
 * something else, for a list row's [SharedRowElement].
 */
@Composable
fun OrbitTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
    reach: LinkReach = LinkReach.Inline,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    color: Color = MaterialTheme.colorScheme.primary,
    fontWeight: FontWeight? = null,
    textFrame: @Composable (text: @Composable () -> Unit) -> Unit = { it() },
) {
    val area = modifier
        .clip(MaterialTheme.shapes.small)
        .throttledClickable(role = Role.Button, onClick = onClick)
    val glyphs = @Composable {
        Text(text, textModifier, color = color, style = style, fontWeight = fontWeight, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val label = @Composable { textFrame(glyphs) }
    when (reach) {
        LinkReach.Slot -> Box(
            area.heightIn(min = Dimens.touchTarget).padding(horizontal = Dimens.space8),
            contentAlignment = Alignment.Center,
            content = { label() },
        )
        LinkReach.Inline -> {
            val base = LocalViewConfiguration.current
            val exact = remember(base) { ExactTouchTarget(base) }
            CompositionLocalProvider(
                LocalViewConfiguration provides exact,
                content = { Box(area.padding(vertical = Dimens.space4), contentAlignment = Alignment.Center, content = { label() }) },
            )
        }
    }
}

/** The platform's view configuration without the 48dp minimum touch target widening. */
private class ExactTouchTarget(base: ViewConfiguration) : ViewConfiguration by base {
    override val minimumTouchTargetSize: DpSize get() = DpSize.Zero
}
