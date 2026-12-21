package com.jassycliq.orbit.data.permissions

import com.jassycliq.orbit.core.permissions.AndroidManifest
import com.jassycliq.orbit.core.permissions.Permission
import kotlin.test.Test
import kotlin.test.assertEquals

/** The runtime names ([manifestName]) must match the `@AndroidManifest` names the compile check reads. */
class PermissionManifestTest {
    @Test
    fun runtimeNamesMatchTheAnnotations() {
        for (permission in Permission.entries) {
            val annotation = Permission::class.java.getField(permission.name).getAnnotation(AndroidManifest::class.java)
            assertEquals(listOf(permission.manifestName), annotation.names.toList(), "Permission.$permission")
        }
    }
}
