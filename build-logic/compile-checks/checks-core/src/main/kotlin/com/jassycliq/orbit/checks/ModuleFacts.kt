package com.jassycliq.orbit.checks

import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.extensions.FirExtensionSessionComponent

/**
 * What the build knows about the module being compiled that its sources don't say, for rules to check code
 * against: the Gradle plugin passes each as `fact=<key>=<value>` (repeatable per key). Keys:
 * - `manifest-permission`: a `<uses-permission>` name from the module's `src/androidMain/AndroidManifest.xml`.
 */
class ModuleFacts(session: FirSession, private val facts: Map<String, Set<String>>) : FirExtensionSessionComponent(session) {
    /** Every value given for [key]; empty when none. */
    fun values(key: String): Set<String> = facts[key].orEmpty()

    companion object {
        const val MANIFEST_PERMISSION = "manifest-permission"

        internal fun parse(options: List<String>): Map<String, Set<String>> = options
            .mapNotNull { option -> option.split('=', limit = 2).takeIf { it.size == 2 } }
            .groupBy(keySelector = { it[0] }, valueTransform = { it[1] })
            .mapValues { (_, values) -> values.toSet() }
    }
}

/** This compilation's [ModuleFacts]. */
val FirSession.moduleFacts: ModuleFacts by FirSession.sessionComponentAccessor()
