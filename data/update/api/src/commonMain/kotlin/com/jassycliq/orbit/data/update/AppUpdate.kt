package com.jassycliq.orbit.data.update

/** A published build newer than the one installed. */
data class AppUpdate(
    val versionCode: Long,
    val versionName: String,
    /** Release notes from the manifest (the commit's subject); blank when there are none. */
    val notes: String,
)
