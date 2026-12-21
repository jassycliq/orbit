package android.content

// Stand-ins for the Android APIs the permission rules look for.
abstract class Context {
    abstract fun checkSelfPermission(permission: String): Int
}

open class ContextWrapper : Context() {
    override fun checkSelfPermission(permission: String): Int = 0
}
