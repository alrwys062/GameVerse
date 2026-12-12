package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.secureKeyStoreDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gameverse_secure_keys"
)

/**
 * Encrypts and stores the user-provided Gemini API key locally using AndroidKeyStore AES-256-GCM.
 * Never embeds or ships any API key in code.
 */
class SecureKeyManager(private val context: Context) {

    private object Keys {
        val ENCRYPTED_GEMINI_KEY = stringPreferencesKey("encrypted_gemini_key")
        val GEMINI_KEY_IV = stringPreferencesKey("gemini_key_iv")
    }

    private val alias = "gameverse_gemini_key_aes"

    val hasApiKeyFlow: Flow<Boolean> = context.secureKeyStoreDataStore.data.map { prefs ->
        !prefs[Keys.ENCRYPTED_GEMINI_KEY].isNullOrBlank() &&
            !prefs[Keys.GEMINI_KEY_IV].isNullOrBlank()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    suspend fun saveGeminiApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            clearGeminiApiKey()
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv

        context.secureKeyStoreDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_GEMINI_KEY] = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            prefs[Keys.GEMINI_KEY_IV] = Base64.encodeToString(iv, Base64.NO_WRAP)
        }
    }

    suspend fun getDecryptedGeminiApiKey(): String? {
        return runCatching {
            val prefs = context.secureKeyStoreDataStore.data.first()
            val cipherB64 = prefs[Keys.ENCRYPTED_GEMINI_KEY] ?: return@runCatching null
            val ivB64 = prefs[Keys.GEMINI_KEY_IV] ?: return@runCatching null
            val cipherBytes = Base64.decode(cipherB64, Base64.NO_WRAP)
            val ivBytes = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, ivBytes))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    suspend fun clearGeminiApiKey() {
        context.secureKeyStoreDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_GEMINI_KEY)
            prefs.remove(Keys.GEMINI_KEY_IV)
        }
    }
}
