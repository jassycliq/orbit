package com.jassycliq.orbit.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals

class ManifestPermissionsTest {
    @Test
    fun readsUsesPermissionNamesButNotComments() {
        val xml = """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <!-- <uses-permission android:name="android.permission.CAMERA" /> -->
                <uses-permission android:name="android.permission.USE_BIOMETRIC" />
                <uses-permission
                    android:name="android.permission.WRITE_EXTERNAL_STORAGE"
                    android:maxSdkVersion="28" />
                <uses-permission-sdk-23 android:name="android.permission.POST_NOTIFICATIONS"/>
                <permission android:name="com.example.OWN" />
            </manifest>
        """.trimIndent()
        assertEquals(
            listOf("android.permission.POST_NOTIFICATIONS", "android.permission.USE_BIOMETRIC", "android.permission.WRITE_EXTERNAL_STORAGE"),
            CompileChecksGradlePlugin().manifestPermissions(xml),
        )
    }
}
