package com.tessera.launcher.data.preference

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Cofre local criptografado via Android Keystore (AES-256-GCM + HMAC-SHA256) e PBKDF2-HMAC-SHA256.
 * Isolado em `tessera_secure_vault.xml` e estritamente excluído de Auto Backup e Device Transfer.
 */
class SecureVaultPreferences(context: Context) {

    private val appContext = context.applicationContext
    private val vaultPrefs: SharedPreferences =
        appContext.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        const val VAULT_PREFS_NAME = "tessera_secure_vault"

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val AES_KEY_ALIAS = "tessera_vault_aes_v1"
        private const val HMAC_KEY_ALIAS = "tessera_vault_hmac_v1"
        private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128

        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 65_536
        private const val PBKDF2_KEY_BITS = 256
        private const val PIN_SALT_BYTES = 16

        private const val KEY_PIN_HASH = "pin_pbkdf2_hash"
        private const val KEY_PIN_SALT = "pin_pbkdf2_salt"
        private const val KEY_PIN_LENGTH = "pin_length"
        private const val KEY_PIN_FAILED_COUNT = "pin_failed_count"
        private const val KEY_PIN_LOCKOUT_UNTIL = "pin_lockout_until_ms"

        private const val MAX_FREE_PIN_ATTEMPTS = 5

        private val secureRandom = SecureRandom()

        fun hashPinPbkdf2(pin: String, salt: ByteArray): ByteArray {
            val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
            return try {
                SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        }
    }

    private fun getOrCreateAesKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getEntry(AES_KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) return@runCatching existing.secretKey

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                AES_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.getOrNull()
    }

    fun computeDeviceHmacHex(payload: String): String? {
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getEntry(HMAC_KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            val secretKey = existing?.secretKey ?: run {
                val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE)
                val spec = KeyGenParameterSpec.Builder(HMAC_KEY_ALIAS, KeyProperties.PURPOSE_SIGN)
                    .setKeySize(256)
                    .build()
                keyGen.init(spec)
                keyGen.generateKey()
            }
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(secretKey)
            val bytes = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
            buildString(bytes.size * 2) {
                for (b in bytes) {
                    append(((b.toInt() ushr 4) and 0xF).toString(16))
                    append((b.toInt() and 0xF).toString(16))
                }
            }
        }.getOrNull()
    }

    fun putEncryptedString(key: String, value: String?) {
        if (value.isNullOrEmpty()) {
            vaultPrefs.edit().remove(key).apply()
            return
        }
        val secretKey = getOrCreateAesKey()
        if (secretKey == null) {
            vaultPrefs.edit().remove(key).apply()
            return
        }
        runCatching {
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
            val encoded = Base64.getEncoder().encodeToString(combined)
            vaultPrefs.edit().putString(key, encoded).apply()
        }
    }

    fun getEncryptedString(key: String): String? {
        val raw = vaultPrefs.getString(key, null) ?: return null
        val secretKey = getOrCreateAesKey() ?: return null
        return runCatching {
            val combined = Base64.getDecoder().decode(raw)
            if (combined.size <= GCM_IV_LENGTH) return@runCatching null
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    fun putLong(key: String, value: Long) {
        vaultPrefs.edit().putLong(key, value).apply()
    }

    fun getLong(key: String, default: Long = 0L): Long = vaultPrefs.getLong(key, default)

    fun putBoolean(key: String, value: Boolean) {
        vaultPrefs.edit().putBoolean(key, value).apply()
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean = vaultPrefs.getBoolean(key, default)

    fun removeKeys(vararg keys: String) {
        val editor = vaultPrefs.edit()
        for (k in keys) editor.remove(k)
        editor.apply()
    }

    // --- PIN de Apps Ocultos (PBKDF2-HMAC-SHA256 + Rate Limiting Exponencial) ---

    fun hasPinConfigured(): Boolean {
        return !vaultPrefs.getString(KEY_PIN_HASH, null).isNullOrBlank() &&
            !vaultPrefs.getString(KEY_PIN_SALT, null).isNullOrBlank()
    }

    fun getConfiguredPinLength(): Int = vaultPrefs.getInt(KEY_PIN_LENGTH, 0)

    fun setPin(rawPin: String) {
        val trimmed = rawPin.trim()
        if (trimmed.isEmpty()) {
            clearPin()
            return
        }
        val salt = ByteArray(PIN_SALT_BYTES).also { secureRandom.nextBytes(it) }
        val hash = hashPinPbkdf2(trimmed, salt)
        vaultPrefs.edit()
            .putString(KEY_PIN_SALT, Base64.getEncoder().encodeToString(salt))
            .putString(KEY_PIN_HASH, Base64.getEncoder().encodeToString(hash))
            .putInt(KEY_PIN_LENGTH, trimmed.length)
            .remove(KEY_PIN_FAILED_COUNT)
            .remove(KEY_PIN_LOCKOUT_UNTIL)
            .apply()
    }

    fun clearPin() {
        vaultPrefs.edit()
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_LENGTH)
            .remove(KEY_PIN_FAILED_COUNT)
            .remove(KEY_PIN_LOCKOUT_UNTIL)
            .apply()
    }

    fun getPinLockoutRemainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        val until = vaultPrefs.getLong(KEY_PIN_LOCKOUT_UNTIL, 0L)
        return (until - nowMs).coerceAtLeast(0L)
    }

    /**
     * Verifica um candidato de PIN em tempo constante.
     * Se `recordFailureOnMismatch` for false (ex.: digitação na barra de pesquisa geral da Home),
     * não penaliza palavras normais digitadas pelo usuário, mas respeita eventual bloqueio ativo.
     */
    fun verifyPin(
        candidate: String,
        recordFailureOnMismatch: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (getPinLockoutRemainingMs(nowMs) > 0L) return false
        val saltB64 = vaultPrefs.getString(KEY_PIN_SALT, null) ?: return false
        val hashB64 = vaultPrefs.getString(KEY_PIN_HASH, null) ?: return false

        val expectedLen = vaultPrefs.getInt(KEY_PIN_LENGTH, 0)
        if (expectedLen > 0 && candidate.length != expectedLen && !recordFailureOnMismatch) {
            return false
        }

        val salt = runCatching { Base64.getDecoder().decode(saltB64) }.getOrNull() ?: return false
        val expectedHash = runCatching { Base64.getDecoder().decode(hashB64) }.getOrNull() ?: return false
        val actualHash = hashPinPbkdf2(candidate, salt)
        val matched = MessageDigest.isEqual(expectedHash, actualHash)

        if (matched) {
            vaultPrefs.edit()
                .remove(KEY_PIN_FAILED_COUNT)
                .remove(KEY_PIN_LOCKOUT_UNTIL)
                .apply()
            return true
        }

        if (recordFailureOnMismatch) {
            val failures = vaultPrefs.getInt(KEY_PIN_FAILED_COUNT, 0) + 1
            val editor = vaultPrefs.edit().putInt(KEY_PIN_FAILED_COUNT, failures)
            if (failures >= MAX_FREE_PIN_ATTEMPTS) {
                val exponent = (failures - MAX_FREE_PIN_ATTEMPTS).coerceIn(0, 4)
                val lockoutDurationMs = (30_000L shl exponent).coerceAtMost(300_000L)
                editor.putLong(KEY_PIN_LOCKOUT_UNTIL, nowMs + lockoutDurationMs)
            }
            editor.apply()
        }
        return false
    }
}
