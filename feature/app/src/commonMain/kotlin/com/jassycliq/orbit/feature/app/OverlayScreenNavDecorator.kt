package com.jassycliq.orbit.feature.app

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MotionScheme
import com.jassycliq.orbit.core.navigation.OverlayScreen
import com.slack.circuit.foundation.animation.AnimatedNavDecorator
import com.slack.circuit.foundation.animation.AnimatedNavEvent
import com.slack.circuit.foundation.animation.AnimatedNavState
import com.slack.circuit.runtime.navigation.NavArgument

/**
 * Wraps the app's navigation decorator so an [OverlayScreen] that the stack itself shows (one opened over
 * another overlay; [OverlayNavDecoration] handles the usual case) fades in and out instead of sliding,
 * with its shared elements flying. Everything else navigates as [delegate] does.
 */
internal class OverlayScreenNavDecoratorFactory(private val delegate: AnimatedNavDecorator.Factory) : AnimatedNavDecorator.Factory {
    override fun <T : NavArgument> create(): AnimatedNavDecorator<T, *> {
        @Suppress("UNCHECKED_CAST")
        return OverlayScreenNavDecorator(delegate.create<T>() as AnimatedNavDecorator<T, AnimatedNavState>)
    }
}

private class OverlayScreenNavDecorator<T : NavArgument>(
    private val delegate: AnimatedNavDecorator<T, AnimatedNavState>,
) : AnimatedNavDecorator<T, AnimatedNavState> by delegate {
    override fun AnimatedContentTransitionScope<AnimatedNavState>.transitionSpec(animatedNavEvent: AnimatedNavEvent): ContentTransform {
        val toOverlay = targetState.active is OverlayScreen
        val fromOverlay = initialState.active is OverlayScreen
        return when {
            // The screen below never visibly changes; it only has to outlast the flight.
            toOverlay && !fromOverlay -> fadeIn(motion.defaultEffectsSpec()) togetherWith ExitTransition.KeepUntilTransitionsFinished
            fromOverlay && !toOverlay -> (EnterTransition.None togetherWith fadeOut(motion.fastEffectsSpec())).apply { targetContentZIndex = -1f }
            else -> with(delegate) { transitionSpec(animatedNavEvent) }
        }
    }
}

/** The theme's motion scheme (OrbitTheme uses the expressive one); decorators run outside composition. */
private val motion = MotionScheme.expressive()
