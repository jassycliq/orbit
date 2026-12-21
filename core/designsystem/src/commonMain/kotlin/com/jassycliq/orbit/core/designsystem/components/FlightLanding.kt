@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Transition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.observeReads

/**
 * Tells a screen that's leaving when its shared elements have landed ([onChange] with true), so whatever they were
 * still showing of it can be handed over. The screen stays in composition for a frame or more after that. [onChange]
 * runs before the first frame at rest is drawn; composition would only find out in the next one. A flight that takes
 * off again (a back swipe let go) gets a false.
 */
@Composable
fun Modifier.onFlightLanded(onChange: (landed: Boolean) -> Unit): Modifier {
    val shared = currentSharedScope() ?: return this
    val transition = shared.navigationScope()?.transition ?: return this
    return then(FlightLandingElement(shared, transition, onChange))
}

private data class FlightLandingElement(
    val shared: SharedTransitionScope,
    val transition: Transition<EnterExitState>,
    val onChange: (Boolean) -> Unit,
) : ModifierNodeElement<FlightLandingNode>() {
    override fun create() = FlightLandingNode(shared, transition, onChange)

    override fun update(node: FlightLandingNode) {
        node.shared = shared
        node.transition = transition
        node.onChange = onChange
        node.observe()
    }
}

private class FlightLandingNode(
    var shared: SharedTransitionScope,
    var transition: Transition<EnterExitState>,
    var onChange: (Boolean) -> Unit,
) : Modifier.Node(), ObserverModifierNode {
    private var flown = false
    private var landed = false

    override fun onAttach() = observe()

    override fun onObservedReadsChanged() = observe()

    fun observe() {
        var leaving = false
        var flying = false
        observeReads {
            leaving = transition.targetState == EnterExitState.PostExit
            flying = shared.isTransitionActive
        }
        flown = leaving && (flown || flying)
        val now = flown && !flying
        if (now == landed) return
        landed = now
        onChange(now)
    }
}
