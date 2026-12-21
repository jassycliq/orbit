@file:Suppress("UNUSED_PARAMETER")

package androidx.compose.runtime

import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

// Stand-ins for the Compose runtime API the rule looks at, so the tests compile without Compose.

interface State<out T> {
    val value: T
}

interface MutableState<T> : State<T> {
    override var value: T
}

interface MutableIntState : State<Int>

fun <T> mutableStateOf(value: T): MutableState<T> = TODO()

fun mutableIntStateOf(value: Int): MutableIntState = TODO()

fun <T> mutableStateListOf(): SnapshotStateList<T> = TODO()

fun <T> derivedStateOf(calculation: () -> T): State<T> = TODO()

fun <T> remember(calculation: () -> T): T = calculation()

fun <T> remember(key1: Any?, calculation: () -> T): T = calculation()

fun <T> Flow<T>.collectAsState(initial: T): State<T> = TODO()

fun <T> StateFlow<T>.collectAsState(): State<T> = TODO()

fun <T> produceState(initialValue: T, producer: suspend () -> Unit): State<T> = TODO()
