package com.jassycliq.orbit.data.platform

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import javax.crypto.KeyGenerator
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toOkioPath

class SecretCipherTest {
    private val dir: File = Files.createTempDirectory("orbit-secrets").toFile()
    private fun newKey() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val cipher = aesGcmSecretCipher(newKey().let { k -> { k } })

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    @Test
    fun roundTripsAndHidesPlaintext() {
        val secret = "refresh-token-ÿ-🔑"
        val stored = cipher.encrypt(secret)
        assertTrue(isEncryptedSecret(stored))
        assertFalse(stored.contains("refresh"))
        assertEquals(secret, cipher.decrypt(stored))
        assertEquals(secret, cipher.open(stored))
    }

    @Test
    fun usesAFreshIvPerValue() {
        assertNotEquals(cipher.encrypt("same"), cipher.encrypt("same"))
    }

    @OptIn(ExperimentalEncodingApi::class)
    @Test
    fun tamperedOrForeignValuesReadAsNull() {
        val stored = cipher.encrypt("token")
        val bytes = Base64.decode(stored.removePrefix("enc1:"))
        bytes[bytes.size - 1] = (bytes.last().toInt() xor 1).toByte()
        assertNull(cipher.decrypt("enc1:" + Base64.encode(bytes)))
        assertNull(cipher.decrypt("enc1:not base64!"))
        assertNull(aesGcmSecretCipher(newKey().let { k -> { k } }).decrypt(stored))
    }

    @Test
    fun legacyPlaintextPassesThrough() {
        assertEquals("abc123", cipher.open("abc123"))
        assertNull(cipher.open(null))
        assertNull(cipher.decrypt("abc123"))
    }

    @Test
    fun desktopKeyFileIsReusedAndOwnerOnly() {
        val file = File(dir, "secrets.key")
        val first = loadOrCreateKey(file)
        assertEquals(first.encoded.toList(), loadOrCreateKey(file).encoded.toList())
        assertEquals(32, file.length())
        runCatching { Files.getPosixFilePermissions(file.toPath()) }.getOrNull()?.let {
            assertEquals(PosixFilePermissions.fromString("rw-------"), it)
        }
    }

    @Test
    fun migratesOnlyLegacyPlaintext() = runTest {
        val token = stringPreferencesKey("token")
        val already = stringPreferencesKey("already")
        val other = stringPreferencesKey("other")
        val store = PreferenceDataStoreFactory.createWithPath {
            File(dir, "test.preferences_pb").toOkioPath()
        }
        val encrypted = cipher.encrypt("kept")
        store.edit {
            it[token] = "plain-token"
            it[already] = encrypted
            it[other] = "not a secret"
        }

        store.encryptLegacySecrets(cipher, listOf(token, already))

        val prefs = store.data.first()
        assertTrue(isEncryptedSecret(prefs[token]!!))
        assertEquals("plain-token", cipher.open(prefs[token]))
        assertEquals(encrypted, prefs[already])
        assertEquals("not a secret", prefs[other])
    }
}
