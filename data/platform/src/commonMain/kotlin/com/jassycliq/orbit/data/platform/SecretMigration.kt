package com.jassycliq.orbit.data.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit

/** Re-writes any of [keys] still holding plaintext (from before encryption) in encrypted form. */
suspend fun DataStore<Preferences>.encryptLegacySecrets(cipher: SecretCipher, keys: Collection<Preferences.Key<String>>) {
    edit { prefs ->
        for (key in keys) {
            val value = prefs[key] ?: continue
            if (!isEncryptedSecret(value)) prefs[key] = cipher.encrypt(value)
        }
    }
}
