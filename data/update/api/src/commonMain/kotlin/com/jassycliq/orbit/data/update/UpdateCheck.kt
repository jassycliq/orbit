package com.jassycliq.orbit.data.update

/** How a check the user asked for ([AppUpdater.checkNow]) went. */
enum class UpdateCheck {
    /** No newer build is published (or this build can't self-update). */
    UpToDate,

    /** A newer build is offered through [AppUpdater.state]. */
    Available,

    /** The manifest couldn't be fetched or read (offline, rate-limited). */
    Failed,
}
