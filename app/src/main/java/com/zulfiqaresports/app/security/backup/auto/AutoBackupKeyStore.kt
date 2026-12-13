package com.zulfiqaresports.app.security.backup.auto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Holds a random passphrase for scheduled, on-device backups.
 * The passphrase is encrypted by an Android Keystore AES-GCM key and is never stored in plain text.
 * These automatic backups are install-bound; portable recovery uses the manually entered passphrase.
 */
class AutoBackupKeyStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun getOrCreatePassphrase(): CharArray = synchronized(INSTANCE_LOCK) {
        val stored = preferences.getString(WRAPPED_PASSPHRASE, null)
        if (stored != null) {
            val plain = unwrap(stored)
            return@synchronized try { plain.toString(Charsets.UTF_8).toCharArray() }
            finally { plain.fill(0) }
        }

        val randomBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val passphrase = Base64.encodeToString(randomBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        randomBytes.fill(0)
        val bytes = passphrase.toByteArray(Charsets.UTF_8)
        try {
            val wrapped = wrap(bytes)
            check(preferences.edit().putString(WRAPPED_PASSPHRASE, wrapped).commit()) {
                "Could not save the automatic backup key envelope"
            }
            passphrase.toCharArray()
        } finally {
            bytes.fill(0)
        }
    }

    private fun wrap(plain: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        var encrypted: ByteArray? = null
        var combined: ByteArray? = null
        return try {
            encrypted = cipher.doFinal(plain)
            combined = cipher.iv + encrypted
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } finally {
            encrypted?.fill(0)
            combined?.fill(0)
        }
    }

    private fun unwrap(value: String): ByteArray {
        val combined = try { Base64.decode(value, Base64.NO_WRAP) }
        catch (error: Exception) { throw IllegalStateException("Automatic backup key envelope is invalid", error) }
        require(combined.size > IV_LENGTH + GCM_TAG_BYTES) { "Automatic backup key envelope is incomplete" }
        val key = loadExistingKey()
            ?: throw IllegalStateException("This installation's automatic backup key is unavailable. Use a portable encrypted backup to recover data after reinstalling.")
        val iv = combined.copyOfRange(0, IV_LENGTH)
        val encrypted = combined.copyOfRange(IV_LENGTH, combined.size)
        return try {
            Cipher.getInstance(TRANSFORMATION).run {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                doFinal(encrypted)
            }
        } catch (error: Exception) {
            throw IllegalStateException("Could not unlock the automatic backup key on this installation", error)
        } finally {
            combined.fill(0)
            iv.fill(0)
            encrypted.fill(0)
        }
    }

    private fun loadExistingKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateKey(): SecretKey {
        loadExistingKey()?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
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

    companion object {
        private const val PREFERENCES = "zfq_auto_backup_key_v1"
        private const val WRAPPED_PASSPHRASE = "wrapped_passphrase"
        private const val KEY_ALIAS = "com.zulfiqaresports.auto_backup_key.v1"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH = 12
        private const val GCM_TAG_BYTES = 16
        private const val GCM_TAG_BITS = 128
        private val INSTANCE_LOCK = Any()
    }
}
