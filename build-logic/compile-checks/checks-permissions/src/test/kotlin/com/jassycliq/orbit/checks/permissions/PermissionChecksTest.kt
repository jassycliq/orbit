package com.jassycliq.orbit.checks.permissions

import com.jassycliq.orbit.checks.CheckHarness
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PermissionChecksTest {
    private val header = """
        import com.jassycliq.orbit.core.permissions.Permission
        import com.jassycliq.orbit.core.permissions.Permissions
        import android.content.ContextWrapper
        import android.hardware.biometrics.BiometricManager
        import androidx.activity.result.contract.ActivityResultContracts
    """

    private fun manifest(vararg names: String) = names.map { "manifest-permission=$it" }

    @Test
    fun `using a permission the module doesn't declare fails`() {
        val result = CheckHarness.compile(
            """
            fun use(permissions: Permissions) {
                permissions.status(Permission.Biometric)
                permissions.status(permission = Permission.Biometric)
                permissions.status(Permission.Both)
            }
            """,
            header = header,
            facts = manifest("android.permission.A"),
        )
        assertEquals(listOf(2, 3, 4), result.errorLines, result.messages)
        assertTrue("android.permission.USE_BIOMETRIC" in result.messages, result.messages)
        assertTrue("android.permission.B" in result.messages && "\"android.permission.A\"" !in result.messages, result.messages)
    }

    @Test
    fun `declared permissions, mapping code and tests pass`() {
        val code = """
            fun use(permissions: Permissions) = permissions.status(Permission.Biometric)
            fun label(permission: Permission) = when (permission) {
                Permission.Biometric -> 1
                Permission.Both -> 2
            }
            """
        val declared = CheckHarness.compile(code, header = header, facts = manifest("android.permission.USE_BIOMETRIC"))
        assertEquals(emptyList(), declared.errorLines, declared.messages)
        assertEquals(emptyList(), CheckHarness.compile(code, header = header, tests = true).errorLines)
    }

    @Test
    fun `platform permission APIs outside the framework fail`() {
        val result = CheckHarness.compile(
            """
            fun check(context: ContextWrapper, biometrics: BiometricManager) {
                context.checkSelfPermission("android.permission.CAMERA")
                biometrics.canAuthenticate(0)
                ActivityResultContracts.RequestPermission()
                ActivityResultContracts.StartActivityForResult()
                context.checkSelfPermission("x") // permissions-ok: the framework itself
            }
            """,
            header = header,
        )
        assertEquals(listOf(2, 3, 4), result.errorLines, result.messages)
    }

    @Test
    fun `the framework module turns the API rule off`() {
        val result = CheckHarness.compile(
            "fun check(context: ContextWrapper) = context.checkSelfPermission(\"x\")",
            header = header,
            disable = listOf("permission-apis"),
        )
        assertEquals(emptyList(), result.errorLines, result.messages)
    }
}
