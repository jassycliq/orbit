package com.jassycliq.orbit.feature.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import com.jassycliq.orbit.core.designsystem.components.OrbitBottomSheet
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.keyboard.KeyBindings
import com.jassycliq.orbit.core.keyboard.KeyChord
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.feature.app.resources.Res
import com.jassycliq.orbit.feature.app.resources.key_alt
import com.jassycliq.orbit.feature.app.resources.key_ctrl
import com.jassycliq.orbit.feature.app.resources.key_end
import com.jassycliq.orbit.feature.app.resources.key_enter
import com.jassycliq.orbit.feature.app.resources.key_escape
import com.jassycliq.orbit.feature.app.resources.key_home
import com.jassycliq.orbit.feature.app.resources.key_page_down
import com.jassycliq.orbit.feature.app.resources.key_page_up
import com.jassycliq.orbit.feature.app.resources.key_shift
import com.jassycliq.orbit.feature.app.resources.key_space
import com.jassycliq.orbit.feature.app.resources.shortcut_back
import com.jassycliq.orbit.feature.app.resources.shortcut_bottom
import com.jassycliq.orbit.feature.app.resources.shortcut_find
import com.jassycliq.orbit.feature.app.resources.shortcut_forward
import com.jassycliq.orbit.feature.app.resources.shortcut_help
import com.jassycliq.orbit.feature.app.resources.shortcut_jump_bar
import com.jassycliq.orbit.feature.app.resources.shortcut_next
import com.jassycliq.orbit.feature.app.resources.shortcut_open
import com.jassycliq.orbit.feature.app.resources.shortcut_open_media
import com.jassycliq.orbit.feature.app.resources.shortcut_or
import com.jassycliq.orbit.feature.app.resources.shortcut_page_down
import com.jassycliq.orbit.feature.app.resources.shortcut_page_up
import com.jassycliq.orbit.feature.app.resources.shortcut_previous
import com.jassycliq.orbit.feature.app.resources.shortcut_refresh
import com.jassycliq.orbit.feature.app.resources.shortcut_tab
import com.jassycliq.orbit.feature.app.resources.shortcut_top
import com.jassycliq.orbit.feature.app.resources.shortcuts_title
import org.jetbrains.compose.resources.stringResource

/** Shortcuts shown per command: the first two chords, so the sheet stays one glance. */
private const val CHORDS_SHOWN = 2

/** Every keyboard shortcut with its keys (Ctrl+/ or ?), like iPadOS's hold-⌘ overlay. */
@Composable
internal fun ShortcutsSheet(onDismiss: () -> Unit) {
    OrbitBottomSheet(
        onDismiss = onDismiss,
        title = stringResource(Res.string.shortcuts_title),
        fullHeight = true,
        content = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Dimens.space16),
                content = { ShortcutRows() },
            )
        },
    )
}

@Composable
private fun ShortcutRows() {
    KeyBindings.all.forEach { (command, chords) ->
            val keys = chords.map { chordLabel(it) }.distinct().take(CHORDS_SHOWN)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Dimens.pagePadding, vertical = Dimens.space12),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(commandLabel(command), style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (keys.size > 1) stringResource(Res.string.shortcut_or, keys[0], keys[1]) else keys.first(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
    }
}

@Composable
private fun commandLabel(command: KeyCommand): String = when (command) {
    KeyCommand.NextItem -> stringResource(Res.string.shortcut_next)
    KeyCommand.PreviousItem -> stringResource(Res.string.shortcut_previous)
    KeyCommand.Open -> stringResource(Res.string.shortcut_open)
    KeyCommand.OpenMedia -> stringResource(Res.string.shortcut_open_media)
    KeyCommand.Back -> stringResource(Res.string.shortcut_back)
    KeyCommand.Forward -> stringResource(Res.string.shortcut_forward)
    KeyCommand.PageDown -> stringResource(Res.string.shortcut_page_down)
    KeyCommand.PageUp -> stringResource(Res.string.shortcut_page_up)
    KeyCommand.ScrollToTop -> stringResource(Res.string.shortcut_top)
    KeyCommand.ScrollToBottom -> stringResource(Res.string.shortcut_bottom)
    KeyCommand.JumpBar -> stringResource(Res.string.shortcut_jump_bar)
    KeyCommand.FindInComments -> stringResource(Res.string.shortcut_find)
    KeyCommand.Refresh -> stringResource(Res.string.shortcut_refresh)
    KeyCommand.ShowShortcuts -> stringResource(Res.string.shortcut_help)
    is KeyCommand.SelectTab -> stringResource(Res.string.shortcut_tab, command.index + 1)
}

@Composable
private fun chordLabel(chord: KeyChord): String {
    val parts = buildList {
        if (chord.primary) add(stringResource(Res.string.key_ctrl))
        if (chord.alt) add(stringResource(Res.string.key_alt))
        if (chord.shift) add(stringResource(Res.string.key_shift))
        add(keyLabel(chord.key))
    }
    return parts.joinToString("+") // not-ui-text: separator between key names
}

@Composable
private fun keyLabel(key: Key): String = when (key) {
    Key.Enter, Key.NumPadEnter -> stringResource(Res.string.key_enter)
    Key.Escape -> stringResource(Res.string.key_escape)
    Key.Spacebar -> stringResource(Res.string.key_space)
    Key.PageUp -> stringResource(Res.string.key_page_up)
    Key.PageDown -> stringResource(Res.string.key_page_down)
    Key.MoveHome -> stringResource(Res.string.key_home)
    Key.MoveEnd -> stringResource(Res.string.key_end)
    else -> keyGlyphs[key] ?: "?" // not-ui-text: unknown key fallback glyph
}

/** Keys shown as the symbol printed on them. */
private val keyGlyphs: Map<Key, String> = mapOf(
    Key.DirectionDown to "↓", // not-ui-text: key glyph
    Key.DirectionUp to "↑", // not-ui-text: key glyph
    Key.DirectionLeft to "←", // not-ui-text: key glyph
    Key.DirectionRight to "→", // not-ui-text: key glyph
    Key.LeftBracket to "[", // not-ui-text: key glyph
    Key.RightBracket to "]", // not-ui-text: key glyph
    Key.Slash to "/", // not-ui-text: key glyph
    Key.J to "J", // not-ui-text: key glyph
    Key.K to "K", // not-ui-text: key glyph
    Key.O to "O", // not-ui-text: key glyph
    Key.M to "M", // not-ui-text: key glyph
    Key.F to "F", // not-ui-text: key glyph
    Key.R to "R", // not-ui-text: key glyph
    Key.F5 to "F5", // not-ui-text: key glyph
    Key.One to "1", // not-ui-text: key glyph
    Key.Two to "2", // not-ui-text: key glyph
    Key.Three to "3", // not-ui-text: key glyph
    Key.Four to "4", // not-ui-text: key glyph
    Key.Five to "5", // not-ui-text: key glyph
)
