package androidx.compose.animation

/** Stand-ins for Compose's shared transitions so the tests compile without Compose. */
enum class EnterExitState { PreEnter, Visible, PostExit }

interface SharedTransitionScope {
    val isTransitionActive: Boolean
}
