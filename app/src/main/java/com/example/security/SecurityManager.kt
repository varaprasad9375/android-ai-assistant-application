package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive API credentials using Android Keystore AES-256-GCM.
 * Never logs, exposes, or transmits raw credentials outside the provider request.
 */
class SecurityManager(context: Context) {

    private val vaultPrefs = context.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existingKey != null) {
            return existingKey.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun storeApiKey(provider: AiProviderType, rawKey: String) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            removeApiKey(provider)
            return
        }
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(trimmed.toByteArray(StandardCharsets.UTF_8))
        val encodedIv = Base64.encodeToString(iv, Base64.NO_WRAP)
        val encodedCiphertext = Base64.encodeToString(ciphertext, Base64.NO_WRAP)

        vaultPrefs.edit {
            putString(ivKey(provider), encodedIv)
            putString(dataKey(provider), encodedCiphertext)
            putString(maskKey(provider), maskApiKey(trimmed))
        }
    }

    /**
     * Retrieves the decrypted key strictly for outbound provider HTTP calls.
     * Callers must never place this value in UI state, logs, or error strings.
     */
    fun getDecryptedApiKey(provider: AiProviderType): String? {
        val encodedIv = vaultPrefs.getString(ivKey(provider), null) ?: return null
        val encodedCiphertext = vaultPrefs.getString(dataKey(provider), null) ?: return null
        return runCatching {
            val iv = Base64.decode(encodedIv, Base64.NO_WRAP)
            val ciphertext = Base64.decode(encodedCiphertext, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec)
            val plaintextBytes = cipher.doFinal(ciphertext)
            String(plaintextBytes, StandardCharsets.UTF_8)
        }.getOrNull()
    }

    fun hasApiKey(provider: AiProviderType): Boolean =
        !vaultPrefs.getString(dataKey(provider), null).isNullOrBlank()

    fun getMaskedApiKey(provider: AiProviderType): String =
        vaultPrefs.getString(maskKey(provider), "") ?: ""

    fun removeApiKey(provider: AiProviderType) {
        vaultPrefs.edit {
            remove(ivKey(provider))
            remove(dataKey(provider))
            remove(maskKey(provider))
        }
    }

    private fun ivKey(provider: AiProviderType) = "iv_${provider.name.lowercase()}"
    private fun dataKey(provider: AiProviderType) = "ct_${provider.name.lowercase()}"
    private fun maskKey(provider: AiProviderType) = "mask_${provider.name.lowercase()}"

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "jarvis_api_vault_aes_key"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val VAULT_PREFS_NAME = "jarvis_secure_vault"

        fun maskApiKey(rawKey: String): String {
            val trimmed = rawKey.trim()
            if (trimmed.isEmpty()) return ""
            return when {
                trimmed.length <= 8 -> "•".repeat(trimmed.length)
                else -> "${trimmed.take(4)}••••••••${trimmed.takeLast(4)}"
            }
        }

        /**
         * Scrubs any occurrence of the raw API key or bearer-like tokens from error messages.
         */
        fun sanitizeError(message: String?, secretToScrub: String? = null): String {
            var clean = message?.trim().orEmpty()
            if (clean.isEmpty()) return "An unexpected error occurred while contacting the provider."
            if (!secretToScrub.isNullOrBlank() && secretToScrub.length >= 4) {
                clean = clean.replace(secretToScrub, "[REDACTED]", ignoreCase = false)
            }
            clean = clean.replace(Regex("AIza[0-9A-Za-z\\-_]{20,}"), "[REDACTED]")
            clean = clean.replace(Regex("sk-[0-9A-Za-z\\-_]{16,}"), "[REDACTED]")
            clean = clean.replace(Regex("Bearer\\s+[0-9A-Za-z\\-_.]+", RegexOption.IGNORE_CASE), "Bearer [REDACTED]")
            return clean.take(240)
        }
    }
}
