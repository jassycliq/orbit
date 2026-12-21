package com.jassycliq.orbit.feature.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import com.jassycliq.orbit.core.designsystem.components.OrbitButton
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.applock.LockState
import com.jassycliq.orbit.data.applock.UnlockPrompt
import com.jassycliq.orbit.feature.app.resources.Res
import com.jassycliq.orbit.feature.app.resources.app_lock_message
import com.jassycliq.orbit.feature.app.resources.app_lock_prompt_title
import com.jassycliq.orbit.feature.app.resources.app_lock_title
import com.jassycliq.orbit.feature.app.resources.app_lock_unlock
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * Covers [content] while the app lock is closed. The content stays composed underneath (so every screen keeps
 * its place and state) but is hidden from touch and TalkBack. Locking asks for the unlock once on its own; after a
 * cancel, the Unlock button asks again.
 */
@Composable
internal fun AppLockGate(appLock: AppLock, content: @Composable () -> Unit) {
    val state by appLock.state.collectAsState()
    var attempts by remember { mutableIntStateOf(0) }
    LaunchedEffect(state, attempts) {
        if (state == LockState.Locked) appLock.unlock(UnlockPrompt(getString(Res.string.app_lock_prompt_title)))
    }
    val covered = state != LockState.Unlocked
    Box(Modifier.fillMaxSize()) {
        Box(if (covered) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize(), content = { content() })
        OrbitCrossfade(state, Modifier.fillMaxSize(), fast = true) { shown ->
            when (shown) {
                LockState.Unlocked -> Unit
                // Settings still loading at launch: a plain cover, so nothing flashes before the lock decides.
                LockState.Checking -> LockCover(content = {})
                LockState.Locked -> LockCover(content = { LockedMessage(onUnlock = { attempts++ }) })
            }
        }
    }
}

/** An opaque layer that swallows every touch meant for the screen under it. */
@Composable
private fun LockCover(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.Center,
        content = { content() },
    )
}

@Composable
private fun LockedMessage(onUnlock: () -> Unit) {
    Column(
        Modifier.padding(Dimens.space32),
        verticalArrangement = Arrangement.spacedBy(Dimens.space16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Dimens.loadingIndicator))
        Text(stringResource(Res.string.app_lock_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            stringResource(Res.string.app_lock_message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OrbitButton(onClick = onUnlock, content = { Text(stringResource(Res.string.app_lock_unlock)) })
    }
}
