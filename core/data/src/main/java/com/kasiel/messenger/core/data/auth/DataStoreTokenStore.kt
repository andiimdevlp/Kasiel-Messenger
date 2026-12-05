package com.kasiel.messenger.core.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tokenDataStore by preferencesDataStore(name = "kasiel_tokens")

/**
 * Guarda os tokens cifrados com uma chave AES/GCM do Android Keystore.
 * A chave nunca sai do Keystore; o DataStore guarda apenas o texto cifrado em Base64.
 */
@Singleton
class DataStoreTokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : TokenStore {

    private val store = context.tokenDataStore

    @Volatile
    private var cachedAccess: String? = null

    override fun currentAccessToken(): String? = cachedAccess

    override suspend fun load(): Tokens? {
        val prefs = store.data.first()
        val encryptedAccess = prefs[ACCESS] ?: return null
        val encryptedRefresh = prefs[REFRESH] ?: return null
        return try {
            val tokens = Tokens(
                access = TokenCrypto.decrypt(encryptedAccess),
                refresh = TokenCrypto.decrypt(encryptedRefresh),
            )
            cachedAccess = tokens.access
            tokens
        } catch (_: Exception) {
            clear()
            null
        }
    }

    override suspend fun save(tokens: Tokens) {
        val encryptedAccess = TokenCrypto.encrypt(tokens.access)
        val encryptedRefresh = TokenCrypto.encrypt(tokens.refresh)
        store.edit { prefs ->
            prefs[ACCESS] = encryptedAccess
            prefs[REFRESH] = encryptedRefresh
        }
        cachedAccess = tokens.access
    }

    override suspend fun clear() {
        cachedAccess = null
        store.edit { it.clear() }
    }

    private companion object {
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
    }
}

private object TokenCrypto {
    private const val ALIAS = "kasiel.tokens"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val packed = cipher.iv + encrypted
        return Base64.encodeToString(packed, Base64.NO_WRAP)
    }

    fun decrypt(encoded: String): String {
        val packed = Base64.decode(encoded, Base64.NO_WRAP)
        require(packed.size > IV_BYTES) { "token cifrado inválido" }
        val iv = packed.copyOfRange(0, IV_BYTES)
        val payload = packed.copyOfRange(IV_BYTES, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(payload), Charsets.UTF_8)
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore",
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }
}
