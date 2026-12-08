/*
 * Apex Launcher (derivative of Zalith Launcher 2)
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.launcher.profile

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.utils.logging.Logger
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Persistence abstraction for serialized Google OAuth tokens.
 */
interface TokenStorage {
    fun read(): String?
    fun write(payload: String)
    fun clear()
}

/**
 * Encrypts and decrypts Google OAuth payloads using an AndroidKeyStore AES-GCM key.
 */
class SecureTokenCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
    private val storageFileProvider: () -> File = {
        File(PathManager.DIR_FILES_PRIVATE, "google_auth.enc")
    }
) : TokenStorage {

    override fun read(): String? {
        val file = runCatching { storageFileProvider() }.getOrNull() ?: return null
        if (!file.isFile) return null
        return runCatching {
            val raw = file.readBytes()
            if (raw.size <= IV_LENGTH_BYTES) return null
            val buffer = ByteBuffer.wrap(raw)
            val iv = ByteArray(IV_LENGTH_BYTES)
            buffer.get(iv)
            val ciphertext = ByteArray(buffer.remaining())
            buffer.get(ciphertext)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.onFailure { th ->
            Logger.warning(TAG, "Failed to decrypt stored OAuth tokens; clearing corrupt payload: ${th.message}")
            file.delete()
        }.getOrNull()
    }

    override fun write(payload: String) {
        val target = storageFileProvider()
        target.parentFile?.mkdirs()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))

        val output = ByteBuffer.allocate(iv.size + ciphertext.size)
            .put(iv)
            .put(ciphertext)
            .array()

        val temp = File(target.parentFile, "${target.name}.tmp")
        temp.writeBytes(output)
        if (!temp.renameTo(target)) {
            target.writeBytes(output)
            temp.delete()
        }
    }

    override fun clear() {
        runCatching {
            val file = storageFileProvider()
            if (file.exists()) file.delete()
            File(file.parentFile, "${file.name}.tmp").delete()
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val TAG = "SecureTokenCipher"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val DEFAULT_KEY_ALIAS = "apex_google_oauth_aes256_gcm"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH_BYTES = 12
        const val GCM_TAG_BITS = 128
    }
}
