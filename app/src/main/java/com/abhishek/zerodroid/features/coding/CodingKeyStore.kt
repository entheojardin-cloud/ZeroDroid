package com.abhishek.zerodroid.features.coding

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Optional local credential storage; ciphertext is excluded from Android backups. */
internal object CodingKeyStore {
    private const val ALIAS = "zerodroid_local_coder_v1"
    private fun file(context: Context) = AtomicFile(File(context.noBackupFilesDir, "coder_key_v1"))
    private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun key(create: Boolean): SecretKey {
        val existing = store().getKey(ALIAS, null) as? SecretKey
        if (existing != null) return existing
        check(create) { "Key unavailable" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }
    fun load(context: Context): String = runCatching {
        val data = file(context).readFully()
        require(data.size in 29..256)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(false), GCMParameterSpec(128, data.copyOfRange(0, 12)))
        cipher.doFinal(data.copyOfRange(12, data.size)).toString(Charsets.UTF_8)
            .also { require(it.matches(Regex("[A-Za-z0-9._-]{16,128}"))) }
    }.getOrDefault("")
    fun save(context: Context, value: String) {
        require(value.matches(Regex("[A-Za-z0-9._-]{16,128}")))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(true))
        require(cipher.iv.size == 12)
        val data = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val destination = file(context)
        val stream = destination.startWrite()
        try {
            stream.write(data)
            destination.finishWrite(stream)
        } catch (e: Exception) {
            destination.failWrite(stream)
            throw e
        }
    }
    @Synchronized
    fun rememberAfterSuccess(context: Context, value: String): Boolean = runCatching {
        if (load(context) != value) save(context, value)
        true
    }.getOrDefault(false)

    fun clear(context: Context) {
        file(context).delete()
        store().deleteEntry(ALIAS)
    }
}
