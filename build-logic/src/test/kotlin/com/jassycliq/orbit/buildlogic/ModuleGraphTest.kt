package com.jassycliq.orbit.buildlogic

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ModuleGraphTest {
    private fun allowed(owner: String, target: String) = assertNull(ModuleGraph.violation(owner, target))
    private fun refused(owner: String, target: String) = assertNotNull(ModuleGraph.violation(owner, target))

    @Test
    fun onlyTheRootCollectsImplementations() {
        allowed(":shared", ":feature:feed")
        allowed(":shared", ":data:reddit:impl")
        refused(":shared", ":androidApp")
        // A catch-all test module like the old :screenshot-tests.
        refused(":screenshot-tests", ":feature:feed")
        refused(":tooling", ":data:reddit:impl")
        allowed(":tooling", ":feature:feed:screen")
    }

    @Test
    fun appShellsWrapTheRoot() {
        allowed(":androidApp", ":shared")
        refused(":androidApp", ":feature:feed")
        refused(":desktopApp", ":data:auth:impl")
    }

    @Test
    fun profileGeneratorOnlyPairsWithTheAndroidShell() {
        allowed(":androidApp", ":baselineprofile")
        allowed(":baselineprofile", ":androidApp")
        refused(":desktopApp", ":baselineprofile")
        refused(":baselineprofile", ":shared")
        refused(":baselineprofile", ":feature:feed")
        refused(":baselineprofile", ":core:model")
    }

    @Test
    fun featuresSeeScreensAndApisOnly() {
        allowed(":feature:feed", ":feature:post:screen")
        allowed(":feature:feed", ":data:reddit:api")
        allowed(":feature:feed", ":core:screenshots")
        refused(":feature:feed", ":feature:post")
        refused(":feature:feed", ":data:reddit:impl")
        refused(":feature:feed", ":shared")
    }

    @Test
    fun leavesStayLeaves() {
        allowed(":feature:feed:screen", ":core:model")
        refused(":feature:feed:screen", ":data:reddit:api")
        allowed(":core:screenshots", ":core:designsystem")
        refused(":core:designsystem", ":feature:feed")
        refused(":core:model", ":data:settings:api")
        allowed(":data:reddit:api", ":core:model")
        refused(":data:reddit:api", ":data:reddit:impl")
        allowed(":data:auth:impl", ":data:platform")
        refused(":data:auth:impl", ":data:reddit:impl")
        refused(":data:platform", ":data:settings:api")
    }
}
