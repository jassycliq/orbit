package androidx.compose.animation.core

/** Stand-in for Compose's transition so the tests compile without Compose. */
class Transition<S>(val currentState: S, val targetState: S) {
    val isRunning: Boolean get() = currentState != targetState
    val label: String? = null
}
