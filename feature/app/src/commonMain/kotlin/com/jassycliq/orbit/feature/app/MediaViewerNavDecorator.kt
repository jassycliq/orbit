package com.jassycliq.orbit.feature.app

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.slack.circuit.foundation.animation.AnimatedNavDecorator
import com.slack.circuit.foundation.animation.AnimatedNavEvent
import com.slack.circuit.foundation.animation.AnimatedNavState
import com.slack.circuit.runtime.navigation.NavArgument

/**
 * Wraps the app's navigation decorator so the media viewer opens over the screen it came from instead of
 * sliding in: the viewer runs its own zoom-from-thumbnail (and backdrop fade) while the screen underneath
 * stays put, and closing fades the viewer away over it. Everything else navigates as [delegate] does.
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
            // The screen below only has to outlast the viewer's opening; it never visibly changes.
            toViewer && !fromViewer -> EnterTransition.None togetherWith fadeOut(tween(VIEWER_OPEN_MS), targetAlpha = 0.99f)
            fromViewer && !toViewer -> (EnterTransition.None togetherWith fadeOut(tween(VIEWER_CLOSE_MS))).apply { targetContentZIndex = -1f }
            else -> with(delegate) { transitionSpec(animatedNavEvent) }
        }
    }
}

/** Long enough for the viewer's opening spring to settle. */
private const val VIEWER_OPEN_MS = 450
private const val VIEWER_CLOSE_MS = 200
