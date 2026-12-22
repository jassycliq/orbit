package com.jassycliq.orbit.data.source.session

import com.jassycliq.orbit.core.coroutines.AppCoroutineScope
import com.jassycliq.orbit.core.coroutines.childScope
import com.jassycliq.orbit.data.source.ActiveUserCoroutineScope
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.SessionCoroutineScope
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope

/** Each session's own scope, a child of the app scope; [SourceSessionGraph] cancels it when the session closes. */
@ContributesTo(SourceSessionScope::class)
@BindingContainer
object SessionCoroutineBindings {
    @Provides
    @SingleIn(SourceSessionScope::class)
    @SessionCoroutineScope
    fun sessionScope(@AppCoroutineScope appScope: CoroutineScope): CoroutineScope = appScope.childScope()
}

/** Each account's own scope, a child of its session's; [AccountSessionGraph] cancels it when the account changes. */
@ContributesTo(ActiveUserScope::class)
@BindingContainer
object AccountCoroutineBindings {
    @Provides
    @SingleIn(ActiveUserScope::class)
    @ActiveUserCoroutineScope
    fun accountScope(@SessionCoroutineScope sessionScope: CoroutineScope): CoroutineScope = sessionScope.childScope()
}
