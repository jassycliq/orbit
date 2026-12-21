package com.jassycliq.orbit.data.platform

/**
 * Encrypts secrets (OAuth tokens, user-entered API keys) before they go into the app DataStore.
 *
 * Stored form is `enc1:` + base64(iv + AES-256-GCM ciphertext + tag). On Android the key lives in the
 * Android Keystore and never leaves it; on desktop it is a random key in an owner-only file next to the
 * DataStore. Values written before encryption existed have no prefix and are read back as-is, so callers
 * can migrate them with [encryptLegacySecrets].
 */
interface SecretCipher {
    fun encrypt(plaintext: String): String

    /** Returns the plaintext, or null if [stored] can't be decrypted (tampered, or the key is gone). */
    fun decrypt(stored: String): String?
}

/** True when [stored] was written by a [SecretCipher] rather than as legacy plaintext. */
fun isEncryptedSecret(stored: String): Boolean = stored.startsWith(SECRET_PREFIX)

/** Reads a stored secret: decrypts encrypted values, passes legacy plaintext through, null if unreadable. */
fun SecretCipher.open(stored: String?): String? = when {
    stored == null -> null
    isEncryptedSecret(stored) -> decrypt(stored)
    else -> stored
}

expect fun createSecretCipher(context: PlatformContext): SecretCipher

internal const val SECRET_PREFIX = "enc1:"
internal const val GCM_IV_BYTES = 12
internal const val GCM_TAG_BITS = 128

/** Loads the key once, on first use, so building the DI graph never touches the keystore or disk. */
internal fun <K> lazyKey(load: () -> K): () -> K {
    val key by lazy(load)
    return { key }
}
