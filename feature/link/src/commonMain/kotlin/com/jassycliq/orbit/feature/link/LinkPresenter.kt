package com.jassycliq.orbit.feature.link

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.model.LinkRouter
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.link.screen.LinkScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException

/**
 * Resolves a share link, then swaps itself for the destination so back skips the lookup: as a deep link's
 * root it becomes the new root, otherwise it's popped before the destination is pushed.
 */
@AssistedInject
class LinkPresenter(
    @Assisted private val screen: LinkScreen,
    @Assisted private val navigator: Navigator,
    private val source: ContentRepository,
) : Presenter<LinkState> {

    @CircuitInject(LinkScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: LinkScreen, navigator: Navigator): LinkPresenter
    }

    @Composable
    override fun present(): LinkState {
        var attempt by rememberSaveable { mutableIntStateOf(0) }
        var failed by rememberSaveable { mutableStateOf(false) }
        var externalUrl by rememberSaveable { mutableStateOf<String?>(null) }
        var leaving by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(attempt) {
            failed = false
            val resolved = try {
                source.resolveShareLink(screen.url)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
                return@LaunchedEffect
            }
            when (val target = LinkRouter.route(resolved)) {
                // Still a share link, or nothing Orbit shows: hand the resolved page to the browser.
                is LinkTarget.ShareLink, is LinkTarget.External -> {
                    leaving = true
                    externalUrl = resolved
                }
                else -> screenFor(target)?.let(::replaceSelf) ?: run { failed = true }
            }
        }

        return LinkState(failed = failed, externalUrl = externalUrl) { event ->
            when (event) {
                LinkEvent.Retry -> attempt++
                LinkEvent.OpenInBrowser -> {
                    leaving = true
                    externalUrl = screen.url
                }
                LinkEvent.ExternalOpened -> {
                    externalUrl = null
                    if (leaving) navigator.pop()
                }
                LinkEvent.Back -> navigator.pop()
            }
        }
    }

    private fun replaceSelf(destination: Screen) {
        if (navigator.peekBackStack().size <= 1) {
            navigator.resetRoot(destination)
        } else {
            navigator.pop()
            navigator.goTo(destination)
        }
    }
}
