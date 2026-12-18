package com.aistudio.synvorix.kxmpzq.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

data class EncryptedSecretPayload(
    val maskedPreview: String,
    val ciphertextBase64: String,
    val ivBase64: String
)

object VaultCrypto {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "synvorix_vault_aes256_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private const val ENCRYPTED_PREFS_NAME = "synvorix_encrypted_prefs"
    private const val DEVICE_SEED_PREFS_NAME = "synvorix_device_vault_seed"
    private const val DEVICE_SEED_KEY = "device_aes_seed_b64"

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var cachedFallbackKey: SecretKey? = null

    @Volatile
    private var cachedEncryptedPrefs: SharedPreferences? = null

    fun init(context: Context) {
        appContextRef = context.applicationContext
    }

    fun getEncryptedPrefs(context: Context): SharedPreferences {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        cachedEncryptedPrefs?.let { return it }
        synchronized(this) {
            cachedEncryptedPrefs?.let { return it }
            val prefs = runCatching {
                val masterKey = MasterKey.Builder(appCtx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    appCtx,
                    ENCRYPTED_PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }.getOrElse {
                appCtx.getSharedPreferences(ENCRYPTED_PREFS_NAME, Context.MODE_PRIVATE)
            }
            cachedEncryptedPrefs = prefs
            return prefs
        }
    }

    fun saveMirrorSecret(context: Context, slot: String, value: String) {
        val clean = value.trim()
        if (clean.isEmpty()) return
        runCatching {
            getEncryptedPrefs(context).edit().putString("secret_$slot", clean).apply()
        }
    }

    fun readMirrorSecret(context: Context, slot: String): String? {
        return runCatching {
            getEncryptedPrefs(context).getString("secret_$slot", null)?.trim()?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun removeMirrorSecret(context: Context, slot: String) {
        runCatching {
            getEncryptedPrefs(context).edit().remove("secret_$slot").apply()
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun getOrCreateKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Throwable) {
            cachedFallbackKey?.let { return it }
            synchronized(this) {
                cachedFallbackKey?.let { return it }
                val ctx = appContextRef
                val rawBytes = if (ctx != null) {
                    val prefs = ctx.getSharedPreferences(DEVICE_SEED_PREFS_NAME, Context.MODE_PRIVATE)
                    val existingB64 = prefs.getString(DEVICE_SEED_KEY, null)
                    if (!existingB64.isNullOrBlank()) {
                        runCatching { Base64.decode(existingB64) }.getOrNull()
                            ?.takeIf { it.size == 32 }
                    } else null
                } else null

                val keyBytes = rawBytes ?: ByteArray(32).also { fresh ->
                    SecureRandom().nextBytes(fresh)
                    ctx?.getSharedPreferences(DEVICE_SEED_PREFS_NAME, Context.MODE_PRIVATE)
                        ?.edit()
                        ?.putString(DEVICE_SEED_KEY, Base64.encode(fresh))
                        ?.apply()
                }
                SecretKeySpec(keyBytes, "AES").also { cachedFallbackKey = it }
            }
        }
    }

    fun maskKey(rawSecret: String): String {
        val trimmed = rawSecret.trim()
        return when {
            trimmed.length <= 4 -> "••••"
            trimmed.length <= 8 -> "••••${trimmed.takeLast(3)}"
            else -> "${trimmed.take(6)}••••${trimmed.takeLast(4)}"
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun encrypt(rawSecret: String): EncryptedSecretPayload {
        val trimmed = rawSecret.trim()
        require(trimmed.length >= 4) { "API key must be at least 4 characters." }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encryptedBytes = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
        val ivBytes = cipher.iv

        return EncryptedSecretPayload(
            maskedPreview = maskKey(trimmed),
            ciphertextBase64 = Base64.encode(encryptedBytes),
            ivBase64 = Base64.encode(ivBytes)
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun decrypt(ciphertextBase64: String, ivBase64: String): Result<String> {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val ivBytes = Base64.decode(ivBase64)
            val cipherBytes = Base64.decode(ciphertextBase64)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, ivBytes))
            val plain = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            Result.success(plain)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
