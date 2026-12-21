package com.jassycliq.orbit.core.model

/**
 * Which data source is active and whether it is set up. Any source reports this the same way, so one
 * generic "set up your source" state can explain what's missing and link to where it's entered.
 */
data class SourceStatus(val kind: SourceKind, val setup: SourceSetup)

/** The data sources Orbit knows. Only [Reddit] has an implementation so far. */
enum class SourceKind { Reddit, Lemmy }

sealed interface SourceSetup {
    /** Everything the source needs is configured. */
    data object Ready : SourceSetup

    /** Browsing works, but signing in (and so every write) needs [missing] first. */
    data class ReadOnly(val missing: List<SourceRequirement>) : SourceSetup

    /** Nothing loads until [missing] is configured. */
    data class NotConfigured(val missing: List<SourceRequirement>) : SourceSetup
}

/** Something the user has to enter before a source works fully. */
enum class SourceRequirement {
    /** An OAuth client id registered with the source (Reddit). */
    ClientId,

    /** Which server to talk to (a Lemmy instance). */
    InstanceUrl,
}
