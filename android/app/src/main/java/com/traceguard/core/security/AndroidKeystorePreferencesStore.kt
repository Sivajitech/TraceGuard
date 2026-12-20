package com.traceguard.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.traceguard.domain.repository.SecureKeyValueStore
import com.traceguard.domain.repository.DeviceIdentityException
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private val Context.securePreferences by preferencesDataStore(name = "traceguard_secure")

@Singleton
class AndroidKeystorePreferencesStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : SecureKeyValueStore {
    override suspend fun read(key: String): String? {
        try {
            val encrypted = context.securePreferences.data.first()[stringPreferencesKey(key)] ?: return null
            return decrypt(encrypted)
        } catch (error: IOException) {
            throw DeviceIdentityException("Could not read local secure data.", error)
        }
    }

    override suspend fun write(key: String, value: String) {
        try {
            val encrypted = encrypt(value)
            context.securePreferences.edit { preferences ->
                preferences[stringPreferencesKey(key)] = encrypted
            }
        } catch (error: GeneralSecurityException) {
            throw DeviceIdentityException("Could not encrypt local secure data.", error)
        } catch (error: IOException) {
            throw DeviceIdentityException("Could not save local secure data.", error)
        }
    }

    private fun encrypt(value: String): String {
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            val payload = ByteBuffer.allocate(cipher.iv.size + encrypted.size)
                .put(cipher.iv)
                .put(encrypted)
                .array()
            return Base64.encodeToString(payload, Base64.NO_WRAP)
        } catch (error: GeneralSecurityException) {
            throw DeviceIdentityException("Could not encrypt local secure data.", error)
        }
    }

    private fun decrypt(encoded: String): String {
        try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            require(payload.size > IV_SIZE) { "Encrypted value is incomplete." }
            val buffer = ByteBuffer.wrap(payload)
            val iv = ByteArray(IV_SIZE).also(buffer::get)
            val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
            return cipher.doFinal(encrypted).toString(Charsets.UTF_8)
        } catch (error: GeneralSecurityException) {
            throw DeviceIdentityException("Could not decrypt local secure data.", error)
        } catch (error: IllegalArgumentException) {
            throw DeviceIdentityException("Local secure data is invalid.", error)
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE).apply {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "traceguard-installation-id"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
        const val TAG_BITS = 128
    }
}
