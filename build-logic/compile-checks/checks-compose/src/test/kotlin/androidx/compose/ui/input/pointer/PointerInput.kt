package androidx.compose.ui.input.pointer

/** Stand-ins for Compose's gesture modifier so the tests compile without Compose UI. */
interface Modifier {
    companion object : Modifier
}

fun Modifier.pointerInput(key1: Any?, block: suspend () -> Unit): Modifier = this

fun Modifier.pointerInput(key1: Any?, key2: Any?, block: suspend () -> Unit): Modifier = this

fun Modifier.pointerInput(vararg keys: Any?, block: suspend () -> Unit): Modifier = this
