package com.jassycliq.orbit.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.autoSaver
import androidx.compose.runtime.saveable.rememberSaveable
import com.slack.circuit.retained.rememberRetained
import kotlin.reflect.KClass

/**
 * What an open detail keeps when it moves between its own page and the pane beside its list. The two are different
 * places in the composition, so `rememberRetained` and `rememberSaveable` can't follow it there; this goes with it.
 * One belongs to each open detail and lives as long as it stays open ([OpenDetails]).
 */
@Stable
class CarriedState {
    internal val values = mutableMapOf<Any, Any>()
}

/** The state that goes with the detail shown here, or null where nothing moves it (a page over the whole app). */
val LocalCarriedState = compositionLocalOf<CarriedState?> { null }

/**
 * `rememberRetained` for a detail that can move between a page and a pane, holding one [T] per screen: group what the
 * screen has loaded in a class of its own, and it's still there on the other side of a fold.
 */
@Composable
inline fun <reified T : Any> rememberCarried(noinline init: () -> T): T = rememberCarried(T::class, init)

@PublishedApi
@Composable
internal fun <T : Any> rememberCarried(type: KClass<T>, init: () -> T): T {
    val carried = LocalCarriedState.current ?: return rememberRetained { init() }
    @Suppress("UNCHECKED_CAST")
    return remember(carried) { carried.values.getOrPut(type) { init() } as T }
}

/** `rememberSaveable` that also moves with the detail. [name] tells a screen's values apart. */
@Composable
fun <T : Any> rememberCarriedSaveable(name: String, saver: Saver<T, out Any> = autoSaver(), init: () -> T): T {
    val carried = LocalCarriedState.current
    @Suppress("UNCHECKED_CAST")
    val value = rememberSaveable(saver = saver) { carried?.values?.get(name) as T? ?: init() }
    // Restored from saved state (after another tab, say), it's a new instance: that's the one to carry on.
    remember(carried, value) { carried?.values?.put(name, value) }
    return value
}
