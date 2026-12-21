package com.jassycliq.orbit.data.platform

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * The platform-neutral half of [SecretCipher]: the `enc1:` + base64 envelope and failure handling. [seal]
 * returns `iv + ciphertext + tag`; [unseal] reverses it and throws on a bad tag.
 */
@OptIn(ExperimentalEncodingApi::class)
internal class EnvelopeSecretCipher(
    private val seal: (ByteArray) -> ByteArray,
    private val unseal: (ByteArray) -> ByteArray,
) : SecretCipher {

    override fun encrypt(plaintext: String): String =
        SECRET_PREFIX + Base64.encode(seal(plaintext.encodeToByteArray()))

    override fun decrypt(stored: String): String? {
        if (!isEncryptedSecret(stored)) return null
        return runCatching {
            unseal(Base64.decode(stored.removePrefix(SECRET_PREFIX))).decodeToString(throwOnInvalidSequence = true)
        }.getOrNull()
    }
}
