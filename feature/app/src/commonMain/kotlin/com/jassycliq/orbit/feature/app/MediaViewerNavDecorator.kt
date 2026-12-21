package com.jassycliq.orbit.feature.app

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.designsystem.components.LeavingScreenGuard
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.slack.circuit.foundation.animation.AnimatedNavDecorator
import com.slack.circuit.foundation.animation.AnimatedNavEvent
import com.slack.circuit.foundation.animation.AnimatedNavState
import com.slack.circuit.runtime.navigation.NavArgument

/**
 * Wraps the app's navigation decorator so the media viewer opens over the screen it came from instead of
 * sliding in: its black backdrop fades in while the tapped thumbnail flies into place as a shared element
 * (`PostMediaKey`), and the screen underneath stays put until the flight lands. Closing fades the backdrop
 * away and flies the media back. Everything else navigates as [delegate] does. Every screen on the app stack
 * also sits in a [LeavingScreenGuard], so it takes no input while it's on its way out.
 */
internal class MediaViewerNavDecoratorFactory(private val delegate: AnimatedNavDecorator.Factory) : AnimatedNavDecorator.Factory {
    override fun <T : NavArgument> create(): AnimatedNavDecorator<T, *> {
        @Suppress("UNCHECKED_CAST")
        return MediaViewerNavDecorator(delegate.create<T>() as AnimatedNavDecorator<T, AnimatedNavState>)
    }
}

private class MediaViewerNavDecorator<T : NavArgument>(
    private val delegate: AnimatedNavDecorator<T, AnimatedNavState>,
) : AnimatedNavDecorator<T, AnimatedNavState> by delegate {
    override fun AnimatedContentTransitionScope<AnimatedNavState>.transitionSpec(animatedNavEvent: AnimatedNavEvent): ContentTransform {
        val toViewer = targetState.active is MediaViewerScreen
        val fromViewer = initialState.active is MediaViewerScreen
        return when {
            // The screen below never visibly changes; it only has to outlast the flight.
            toViewer && !fromViewer -> fadeIn(motion.defaultEffectsSpec()) togetherWith ExitTransition.KeepUntilTransitionsFinished
            fromViewer && !toViewer -> (EnterTransition.None togetherWith fadeOut(motion.fastEffectsSpec())).apply { targetContentZIndex = -1f }
            else -> with(delegate) { transitionSpec(animatedNavEvent) }
        }
    }

    @Composable
    override fun AnimatedContentScope.Decoration(targetState: AnimatedNavState, innerContent: @Composable (T) -> Unit) {
        val screen = this
        with(delegate) { Decoration(targetState, innerContent = { arg -> LeavingScreenGuard(screen, content = { innerContent(arg) }) }) }
    }
}

/** The theme's motion scheme (OrbitTheme uses the expressive one); decorators run outside composition. */
private val motion = MotionScheme.expressive()
