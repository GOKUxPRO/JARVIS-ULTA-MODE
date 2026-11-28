package com.jarvispro.stark.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Named slots so callers never pass raw preference keys around. */
object SecretSlots {
    const val GROQ_API_KEY = "groq_api_key"
}

/** Safe to show in UI. Never contains the secret or any ciphertext. */
class SecureStorageException(message: String) : Exception(message)

/**
 * Stores secrets encrypted with an AES-256-GCM key that lives in the Android Keystore.
 * Only ciphertext and a random IV are written to private SharedPreferences.
 *
 * Rules:
 * - Plaintext is never written to disk or logged.
 * - Corrupted or unrecoverable entries are removed and reported as missing.
 * - Keystore failures return a [SecureStorageException] with a fixed message.
 */
class SecureKeyStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun save(slot: String, secret: String): Result<Unit> {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, existingKey() ?: generateKey())
            val ciphertext = cipher.doFinal(secret.toByteArray(Charsets.UTF_8))
            val blob = encodeBlob(cipher.iv, ciphertext)
            if (prefs.edit().putString(prefKey(slot), blob).commit()) {
                Result.success(Unit)
            } else {
                Result.failure(SecureStorageException(SAVE_FAILED))
            }
        } catch (e: GeneralSecurityException) {
            Result.failure(SecureStorageException(SAVE_FAILED))
        } catch (e: IOException) {
            Result.failure(SecureStorageException(SAVE_FAILED))
        } catch (e: ProviderException) {
            Result.failure(SecureStorageException(SAVE_FAILED))
        }
    }

    /** Returns the decrypted secret, or null if it is missing or cannot be recovered. */
    @Synchronized
    fun read(slot: String): String? {
        val blob = prefs.getString(prefKey(slot), null) ?: return null
        val decoded = decodeBlob(blob) ?: return discard(slot)
        val key = existingKey() ?: return discard(slot)
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, decoded.iv))
            String(cipher.doFinal(decoded.ciphertext), Charsets.UTF_8)
        } catch (e: AEADBadTagException) {
            discard(slot)
        } catch (e: KeyPermanentlyInvalidatedException) {
            discard(slot)
        } catch (e: GeneralSecurityException) {
            null
        } catch (e: ProviderException) {
            null
        }
    }

    @Synchronized
    fun delete(slot: String) {
        prefs.edit().remove(prefKey(slot)).apply()
    }

    private fun discard(slot: String): String? {
        prefs.edit().remove(prefKey(slot)).apply()
        return null
    }

    private fun existingKey(): SecretKey? = try {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
    } catch (e: GeneralSecurityException) {
        null
    } catch (e: IOException) {
        null
    }

    private fun generateKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "jarvis_secure_store"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "jarvis_secret_aes_gcm_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
        const val SAVE_FAILED = "Could not store the key securely on this device."
    }
}

private fun prefKey(slot: String): String = "secret.$slot"

internal data class DecodedBlob(val iv: ByteArray, val ciphertext: ByteArray)

private const val BLOB_SEPARATOR = ":"
private const val GCM_IV_BYTES = 12

/** Encodes IV and ciphertext as "base64(iv):base64(ciphertext)". */
internal fun encodeBlob(iv: ByteArray, ciphertext: ByteArray): String {
    val encoder = Base64.getEncoder()
    return encoder.encodeToString(iv) + BLOB_SEPARATOR + encoder.encodeToString(ciphertext)
}

/** Returns null for any malformed blob. Never throws. */
internal fun decodeBlob(blob: String): DecodedBlob? {
    val parts = blob.split(BLOB_SEPARATOR)
    if (parts.size != 2) return null
    return try {
        val decoder = Base64.getDecoder()
        val iv = decoder.decode(parts[0])
        val ciphertext = decoder.decode(parts[1])
        if (iv.size != GCM_IV_BYTES || ciphertext.isEmpty()) {
            null
        } else {
            DecodedBlob(iv, ciphertext)
        }
    } catch (e: IllegalArgumentException) {
        null
    }
}