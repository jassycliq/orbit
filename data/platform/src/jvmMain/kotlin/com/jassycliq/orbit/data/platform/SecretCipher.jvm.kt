package com.jassycliq.orbit.data.platform

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.SecureRandom
import javax.crypto.spec.SecretKeySpec

/**
 * Desktop has no hardware keystore, so the key is a random AES-256 key in `~/.orbit/secrets.key`, readable
 * only by the owner. This keeps tokens out of the plain DataStore file; it is not protection against
 * someone who can read the user's home directory.
 */
actual fun createSecretCipher(context: PlatformContext): SecretCipher =
    aesGcmSecretCipher(lazyKey { loadOrCreateKey(File(orbitDataDir(), KEY_FILE)) })

internal fun loadOrCreateKey(file: File): SecretKeySpec {
    if (file.exists()) {
        val bytes = file.readBytes()
        if (bytes.size == KEY_BYTES) return SecretKeySpec(bytes, "AES")
    }
    val bytes = ByteArray(KEY_BYTES).also { SecureRandom().nextBytes(it) }
    file.parentFile?.let { if (!it.exists() && !it.mkdirs()) throw IOException("Failed to create ${it.absolutePath}") }
    val tmp = File(file.parentFile, "${file.name}.tmp")
    tmp.delete()
    tmp.createNewFile()
    restrictToOwner(tmp)
    tmp.writeBytes(bytes)
    if (!tmp.renameTo(file)) {
        file.delete()
        if (!tmp.renameTo(file)) throw IOException("Failed to write ${file.absolutePath}")
    }
    return SecretKeySpec(bytes, "AES")
}

private fun restrictToOwner(file: File) {
    runCatching {
        Files.setPosixFilePermissions(file.toPath(), PosixFilePermissions.fromString("rw-------"))
    }.onFailure {
        // Non-POSIX filesystem (Windows): fall back to java.io owner-only flags.
        file.setReadable(false, false); file.setReadable(true, true)
        file.setWritable(false, false); file.setWritable(true, true)
    }
}

private const val KEY_FILE = "secrets.key"
private const val KEY_BYTES = 32
