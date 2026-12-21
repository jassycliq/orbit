package com.jassycliq.orbit.data.auth

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jassycliq.orbit.core.model.Accounts

/**
 * DataStore layout for signed-in accounts: the ordered list and the active name, plus one set of token keys
 * per account (keyed by the lowercased username, since Reddit names are case-insensitive). Token values are
 * stored encrypted by the caller.
 */
internal object AccountKeys {
    val ACCOUNTS = stringPreferencesKey("auth_accounts")
    val ACTIVE = stringPreferencesKey("auth_active_account")

    fun refresh(username: String) = stringPreferencesKey("auth_refresh_token:${username.lowercase()}")
    fun access(username: String) = stringPreferencesKey("auth_access_token:${username.lowercase()}")
    fun expiresAt(username: String) = longPreferencesKey("auth_expires_at:${username.lowercase()}")

    // The single-account layout from before multi-account support.
    private val LEGACY_REFRESH = stringPreferencesKey("auth_refresh_token")
    private val LEGACY_ACCESS = stringPreferencesKey("auth_access_token")
    private val LEGACY_EXPIRES_AT = longPreferencesKey("auth_expires_at")
    private val LEGACY_USERNAME = stringPreferencesKey("auth_username")

    /** Usernames can't contain newlines, so a newline-joined string is a safe list encoding. */
    private const val SEPARATOR = "\n"

    fun read(prefs: Preferences): Accounts {
        val names = prefs[ACCOUNTS]?.split(SEPARATOR)?.filter { it.isNotBlank() }.orEmpty()
            // An account without a refresh token can't make requests, so it isn't signed in.
            .filter { prefs[refresh(it)] != null }
        val active = prefs[ACTIVE]?.takeIf { a -> names.any { it.equals(a, ignoreCase = true) } } ?: names.firstOrNull()
        return Accounts(names, active)
    }

    fun write(prefs: MutablePreferences, accounts: Accounts) {
        if (accounts.isEmpty) prefs.remove(ACCOUNTS) else prefs[ACCOUNTS] = accounts.usernames.joinToString(SEPARATOR)
        val active = accounts.active
        if (active == null) prefs.remove(ACTIVE) else prefs[ACTIVE] = active
    }

    fun forget(prefs: MutablePreferences, username: String) {
        prefs.remove(refresh(username))
        prefs.remove(access(username))
        prefs.remove(expiresAt(username))
    }

    /**
     * Moves a signed-in account from the old single-account keys into the per-account layout. [seal] turns a
     * stored token into its encrypted form (a no-op for values that already are).
     */
    fun migrateLegacy(prefs: MutablePreferences, seal: (String) -> String = { it }) {
        val username = prefs[LEGACY_USERNAME]
        val refreshToken = prefs[LEGACY_REFRESH]
        if (username != null && refreshToken != null) {
            prefs[refresh(username)] = seal(refreshToken)
            prefs[LEGACY_ACCESS]?.let { prefs[access(username)] = seal(it) }
            prefs[LEGACY_EXPIRES_AT]?.let { prefs[expiresAt(username)] = it }
            write(prefs, read(prefs).add(username))
        }
        prefs.remove(LEGACY_USERNAME)
        prefs.remove(LEGACY_REFRESH)
        prefs.remove(LEGACY_ACCESS)
        prefs.remove(LEGACY_EXPIRES_AT)
    }
}
