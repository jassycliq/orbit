package androidx.compose.runtime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.GlobalScope

/** Stand-in for Compose's function so the tests compile without the Compose runtime. */
@Suppress("ORBIT_AD_HOC_COROUTINES")
fun rememberCoroutineScope(): CoroutineScope = GlobalScope
