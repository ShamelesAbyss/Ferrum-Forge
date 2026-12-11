package com.shamelessabyss.ferrumforge.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.compilerSettingsDataStore by preferencesDataStore(name = "ferrum_compiler_settings")
private val endpointKey = stringPreferencesKey("compiler_endpoint")
private val encryptedTokenKey = stringPreferencesKey("encrypted_compiler_token")

/** In-memory settings. The bearer token is decrypted only for an explicit compile session. */
data class SelfHostedCompilerSettings(
    val endpoint: String = "",
    val token: String = ""
) {
    val isConfigured: Boolean get() = endpoint.isNotBlank() && token.isNotBlank()
}

/** Stores the endpoint in DataStore and the bearer token only as Android-Keystore AES-GCM ciphertext. */
object CompilerBackendSettingsStore {
    private const val KEY_ALIAS = "ferrum-forge-compiler-token-v1"
    private const val IV_BYTES = 12

    fun settings(context: Context): Flow<SelfHostedCompilerSettings> =
        context.applicationContext.compilerSettingsDataStore.data
            .map { preferences ->
                val encrypted = preferences[encryptedTokenKey].orEmpty()
                val token = if (encrypted.isEmpty()) "" else runCatching { decrypt(encrypted) }.getOrDefault("")
                SelfHostedCompilerSettings(
                    endpoint = preferences[endpointKey].orEmpty(),
                    token = token
                )
            }
            .flowOn(Dispatchers.IO)

    suspend fun save(context: Context, endpoint: String, token: String) = withContext(Dispatchers.IO) {
        val encryptedToken = encrypt(token)
        context.applicationContext.compilerSettingsDataStore.edit { preferences ->
            preferences[endpointKey] = endpoint.trim().trimEnd('/')
            preferences[encryptedTokenKey] = encryptedToken
        }
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        context.applicationContext.compilerSettingsDataStore.edit { preferences ->
            preferences.remove(endpointKey)
            preferences.remove(encryptedTokenKey)
        }
        runCatching {
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(KEY_ALIAS)
        }
    }

    private fun encrypt(token: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = cipher.doFinal(token.toByteArray(StandardCharsets.UTF_8))
        val payload = cipher.iv + ciphertext
        return Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val payload = Base64.decode(encoded, Base64.NO_WRAP)
        require(payload.size > IV_BYTES) { "Encrypted token is incomplete." }
        val iv = payload.copyOfRange(0, IV_BYTES)
        val ciphertext = payload.copyOfRange(IV_BYTES, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
