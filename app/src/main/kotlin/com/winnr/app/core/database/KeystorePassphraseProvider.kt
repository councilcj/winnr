package com.winnr.app.core.database

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Optional SQLCipher support. A random 32-byte passphrase is generated once and stored wrapped by a
 * hardware-backed AES-GCM key in the Android Keystore, so it never exists in plaintext on disk.
 * Encryption uses its own database file (winnr_encrypted.db); the plain file is left untouched so enabling it
 * is always reversible. Settings (Phase 7) migrates data across using the JSON backup/restore flow.
 */
@Singleton
class KeystorePassphraseProvider @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEncryptionEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)

    fun setEncryptionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    /** Returns the passphrase when encryption is enabled, otherwise null (plain database). */
    fun passphraseOrNull(): ByteArray? {
        if (!isEncryptionEnabled()) return null
        val stored = prefs.getString(KEY_WRAPPED, null)
        return if (stored == null) createAndStore() else unwrap(stored)
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun secretKey(): SecretKey {
        val ks = keyStore()
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun createAndStore(): ByteArray {
        val passphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val blob = cipher.iv + cipher.doFinal(passphrase)
        prefs.edit().putString(KEY_WRAPPED, Base64.encodeToString(blob, Base64.NO_WRAP)).apply()
        return passphrase
    }

    private fun unwrap(stored: String): ByteArray {
        val blob = Base64.decode(stored, Base64.NO_WRAP)
        val iv = blob.copyOfRange(0, IV_LENGTH)
        val body = blob.copyOfRange(IV_LENGTH, blob.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(body)
    }

    private companion object {
        const val PREFS = "winnr_db_security"
        const val KEY_ENABLED = "encryption_enabled"
        const val KEY_WRAPPED = "wrapped_passphrase"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "winnr_db_wrap_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
    }
}
