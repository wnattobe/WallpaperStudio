package com.wallpaperstudio.app.credentials

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted at-rest storage for provider API keys.
 *
 * Keys never go to DataStore, SharedPreferences, Room, BuildConfig or resources:
 * each value is sealed with AES/GCM using a key that lives in the Android
 * Keystore (and therefore never leaves the device's secure hardware/derived
 * storage), and the ciphertext is written to a private app file.
 *
 * Honest limitation: this protects credentials at rest (backups, file copies,
 * a rooted dump of the app's data directory). A client-side key is still
 * recoverable from a running app or from its own network traffic by a
 * determined attacker with physical access; a production release that needs
 * stronger guarantees should proxy these APIs through a backend.
 */
interface ApiKeyStore {
    suspend fun put(providerKey: String, apiKey: String)
    suspend fun get(providerKey: String): String?
    suspend fun delete(providerKey: String)
    /** Provider keys that currently have a decryptable, non-blank entry. */
    suspend fun configured(): Set<String>

    /**
     * All decryptable entries in a single pass. Startup uses this so every
     * ciphertext is decrypted once instead of once for `configured()` and again
     * for each `get()`.
     */
    suspend fun readAll(): Map<String, String>
}

/**
 * Keystore-backed [ApiKeyStore].
 *
 * Restore safety: a backup that captured the ciphertext but not the Keystore
 * key (Keystore material is never backed up) cannot be decrypted. Only entries
 * with a *permanent* authentication/format failure are dropped and reported as
 * needing a key again. Transient Keystore/I/O failures leave the ciphertext
 * untouched so a locked device or a busy filesystem cannot silently destroy
 * the user's keys. The whole directory is already excluded from backup rules.
 */
class KeystoreApiKeyStore(context: Context) : ApiKeyStore {

    private val directory = File(context.filesDir, "secure_credentials")
    private val file = File(directory, FILE_NAME)
    private val mutex = Mutex()

    override suspend fun put(providerKey: String, apiKey: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val entries = readEntries().toMutableMap()
            entries[providerKey] = encrypt(apiKey)
            writeEntries(entries)
        }
    }

    override suspend fun get(providerKey: String): String? = readAll()[providerKey]

    override suspend fun delete(providerKey: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val entries = readEntries()
            if (providerKey !in entries) return@withContext
            writeEntries(entries - providerKey)
        }
    }

    override suspend fun configured(): Set<String> = readAll().keys

    override suspend fun readAll(): Map<String, String> = mutex.withLock {
        withContext(Dispatchers.IO) {
            val entries = readEntries()
            val usable = LinkedHashMap<String, String>()
            val permanentlyBroken = ArrayList<String>()
            entries.forEach { (provider, sealed) ->
                try {
                    val plain = decrypt(sealed)
                    if (plain.isNullOrBlank()) {
                        // A blank payload cannot be produced by encrypt(); treat
                        // it as a malformed record rather than a valid key.
                        permanentlyBroken += provider
                    } else {
                        usable[provider] = plain
                    }
                } catch (e: PermanentKeyFailure) {
                    permanentlyBroken += provider
                }
                // Transient failures (Keystore temporarily unavailable, I/O)
                // intentionally leave the entry on disk for the next attempt.
            }
            if (permanentlyBroken.isNotEmpty()) {
                runCatching { writeEntries(entries - permanentlyBroken) }
            }
            usable
        }
    }

    // --- crypto -----------------------------------------------------------

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    /** Returns `v1:<iv b64>:<ciphertext b64>`. */
    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return "v1:" + Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    /**
     * Returns null on a transient failure, throws [PermanentKeyFailure] only
     * when the record itself can never be decrypted again.
     */
    private fun decrypt(sealed: String): String? = try {
        val parts = sealed.split(':')
        if (parts.size != 3 || parts[0] != "v1") {
            throw PermanentKeyFailure(IllegalArgumentException("unsupported key format"))
        }
        val iv = Base64.decode(parts[1], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[2], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    } catch (e: AEADBadTagException) {
        throw PermanentKeyFailure(e)
    } catch (e: KeyPermanentlyInvalidatedException) {
        throw PermanentKeyFailure(e)
    } catch (e: IllegalArgumentException) {
        // Bad Base64 / bad GCM parameters: the record is malformed for good.
        throw PermanentKeyFailure(e)
    } catch (e: GeneralSecurityException) {
        null
    } catch (e: IOException) {
        null
    }

    /** Raised only for a record that must be dropped (auth tag / format error). */
    private class PermanentKeyFailure(cause: Throwable) : Exception(cause)

    // --- file -------------------------------------------------------------

    private fun readEntries(): Map<String, String> {
        if (!file.exists()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        runCatching {
            file.forEachLine { line ->
                val separator = line.indexOf('|')
                if (separator > 0 && separator < line.length - 1) {
                    val provider = line.substring(0, separator)
                    val payload = line.substring(separator + 1)
                    if (provider.isNotBlank() && payload.startsWith("v1:")) out[provider] = payload
                }
            }
        }
        return out
    }

    private fun writeEntries(entries: Map<String, String>) {
        if (!directory.exists()) directory.mkdirs()
        if (entries.isEmpty()) {
            AtomicFile(file).delete()
            return
        }
        val payload = entries.entries.joinToString("\n") { (provider, sealed) ->
            "$provider|$sealed"
        }.toByteArray(Charsets.UTF_8)
        // AtomicFile writes to a backup file and renames, so a crash or a full
        // disk never leaves api_keys.bin half-written.
        val atomic = AtomicFile(file)
        val output = atomic.startWrite()
        try {
            output.write(payload)
            atomic.finishWrite(output)
        } catch (e: IOException) {
            atomic.failWrite(output)
            throw e
        }
    }

    private companion object {
        const val FILE_NAME = "api_keys.bin"
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "wallpaper_studio_api_credentials_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
    }
}
